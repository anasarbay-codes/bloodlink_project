package com.blood.bloodlink.service;

import com.blood.bloodlink.dto.InteractionDto.*;
import com.blood.bloodlink.dto.PageResponse;
import com.blood.bloodlink.entity.BloodRequest;
import com.blood.bloodlink.entity.DonorProfile;
import com.blood.bloodlink.entity.Interaction;
import com.blood.bloodlink.entity.InteractionContactShare;
import com.blood.bloodlink.entity.InteractionContactShare.Key;
import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.repository.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class InteractionService {
    private final InteractionRepository interactions;
    private final InteractionContactShareRepository shares;
    private final UserRepository users;
    private final BloodRequestRepository requests;
    private final DonorProfileRepository donors;

    public InteractionService(InteractionRepository interactions, InteractionContactShareRepository shares,
                              UserRepository users, BloodRequestRepository requests, DonorProfileRepository donors) {
        this.interactions = interactions;
        this.shares = shares;
        this.users = users;
        this.requests = requests;
        this.donors = donors;
    }

    public InteractionView create(long actorId, InteractionWrite input) {
        long receiverId = input.type() == InteractionType.OFFER
                ? requests.findOwnerId(input.bloodRequestId()).orElseThrow(InteractionService::notFound)
                : input.receiverId();
        if (actorId == receiverId) {
            throw new ApiException(400, "SELF_INTERACTION", "Vous ne pouvez pas vous adresser une interaction.");
        }
        var accounts = lockAccounts(actorId, receiverId, actorId);
        var request = lockRequest(input.bloodRequestId());
        if (!active(accounts.receiver()) || !requestAccessible(request, input.type(), accounts)) throw notFound();
        var donor = lockDonor(input.type(), accounts);
        if (!donorEligible(input.type(), donor)) {
            throw input.type() == InteractionType.SOLICITATION ? notFound() : interactionNotAllowed();
        }
        try {
            return InteractionView.from(interactions.saveAndFlush(
                    new Interaction(accounts.sender(), accounts.receiver(), input.bloodRequestId(), input.type(), input.message())));
        } catch (DataIntegrityViolationException exception) {
            if (isPendingDuplicate(exception)) {
                throw new ApiException(409, "DUPLICATE_INTERACTION", "Une interaction identique est déjà en attente.");
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<InteractionView> list(long actorId, InteractionQuery query) {
        var pageable = query.page().toPageRequest("id");
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            long total = query.received() ? interactions.countByReceiverId(actorId) : interactions.countBySenderId(actorId);
            return PageResponse.from(new PageImpl<InteractionView>(List.of(), pageable, total));
        }
        var page = query.received() ? interactions.findByReceiverId(actorId, pageable)
                : interactions.findBySenderId(actorId, pageable);
        return PageResponse.from(page.map(InteractionView::from));
    }

    public InteractionView finish(long actorId, long id, InteractionStatusPatch patch) {
        var participants = interactions.findParticipants(id, actorId).orElseThrow(InteractionService::notFound);
        var accounts = lockAccounts(participants.getSenderId(), participants.getReceiverId(), actorId);
        boolean accept = patch.status() == InteractionStatus.ACCEPTED;
        var request = lockRequest(participants.getBloodRequestId());
        var donor = accept ? lockDonor(participants.getType(), accounts) : null;
        var interaction = interactions.lockById(id).orElseThrow(InteractionService::notFound);
        long authorized = patch.status() == InteractionStatus.CANCELLED
                ? accounts.sender().getId() : accounts.receiver().getId();
        if (authorized != actorId) throw forbidden();
        requireStatus(interaction, InteractionStatus.PENDING);
        if (accept && (!active(accounts.other(actorId)) || !requestAccessible(request, interaction.getType(), accounts)
                || !donorEligible(interaction.getType(), donor))) throw interactionNotAllowed();
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (interactions.finishPending(id, patch.status(), now) != 1) throw invalidTransition();
        return InteractionView.from(interaction, accounts.sender(), accounts.receiver(), patch.status(), now);
    }

    public ContactShareView readContact(long actorId, long id) {
        User other = lockAcceptedParticipant(actorId, id);
        if (!active(other)) throw notFound();
        return shares.findById(new Key(id, other.getId())).map(ContactShareView::from)
                .orElseThrow(InteractionService::notFound);
    }

    public void replaceContact(long actorId, long id, ContactShareWrite input) {
        if (!active(lockAcceptedParticipant(actorId, id))) throw interactionNotAllowed();
        var key = new Key(id, actorId);
        var existing = shares.findById(key);
        if (existing.isPresent()) {
            existing.get().replace(input.phone(), input.contactEmail());
        } else {
            shares.save(new InteractionContactShare(key, input.phone(), input.contactEmail()));
        }
    }

    public void removeContact(long actorId, long id) {
        lockAcceptedParticipant(actorId, id);
        shares.deleteById(new Key(id, actorId));
    }

    private User lockAcceptedParticipant(long actorId, long id) {
        var participants = interactions.findParticipants(id, actorId).orElseThrow(InteractionService::notFound);
        var accounts = lockAccounts(participants.getSenderId(), participants.getReceiverId(), actorId);
        requireStatus(interactions.lockById(id).orElseThrow(InteractionService::notFound), InteractionStatus.ACCEPTED);
        return accounts.other(actorId);
    }

    private Accounts lockAccounts(long senderId, long receiverId, long actorId) {
        // Shared ordering: ascending user IDs, request row, donor profile, then interaction.
        User first = users.lockById(Math.min(senderId, receiverId)).orElseThrow(InteractionService::notFound);
        User second = users.lockById(Math.max(senderId, receiverId)).orElseThrow(InteractionService::notFound);
        var accounts = senderId < receiverId ? new Accounts(first, second) : new Accounts(second, first);
        User actor = senderId == actorId ? accounts.sender() : accounts.receiver();
        if (!active(actor)) throw new ApiException(403, "ACCOUNT_SUSPENDED", "Ce compte est suspendu.");
        if (actor.getRole() != Role.USER) throw forbidden();
        return accounts;
    }

    private BloodRequest lockRequest(Long id) {
        return id == null ? null : requests.lockById(id).orElseThrow(InteractionService::notFound);
    }

    private DonorProfile lockDonor(InteractionType type, Accounts accounts) {
        long id = (type == InteractionType.SOLICITATION ? accounts.receiver() : accounts.sender()).getId();
        return donors.lockByUserId(id).orElse(null);
    }

    private static boolean requestAccessible(BloodRequest request, InteractionType type, Accounts accounts) {
        if (request == null) return type == InteractionType.SOLICITATION;
        User expectedOwner = type == InteractionType.SOLICITATION ? accounts.sender() : accounts.receiver();
        return request.getRequester().getId().equals(expectedOwner.getId())
                && request.getStatus() == RequestStatus.OPEN && !request.isModeratedHidden() && active(expectedOwner);
    }

    private static boolean donorEligible(InteractionType type, DonorProfile donor) {
        return donor != null && !donor.isModeratedHidden()
                && (type == InteractionType.OFFER || (donor.isAvailable() && donor.isPublished()));
    }

    private static boolean isPendingDuplicate(DataIntegrityViolationException exception) {
        for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation && violation.getSQLException().getErrorCode() == 1062) {
                String name = violation.getConstraintName();
                return "interaction_pending_unique".equals(name)
                        || "interactions.interaction_pending_unique".equals(name);
            }
        }
        return false;
    }

    private static boolean active(User user) { return user.getAccountStatus() == AccountStatus.ACTIVE; }

    private static void requireStatus(Interaction interaction, InteractionStatus status) {
        if (interaction.getStatus() != status) throw invalidTransition();
    }

    private static ApiException invalidTransition() {
        return new ApiException(409, "INVALID_TRANSITION", "L’état de cette interaction ne permet pas cette action.");
    }

    private static ApiException interactionNotAllowed() {
        return new ApiException(409, "INTERACTION_NOT_ALLOWED", "Cette interaction ne permet pas cette action.");
    }

    private static ApiException notFound() {
        return new ApiException(404, "NOT_FOUND", "Ressource introuvable.");
    }

    private static ApiException forbidden() {
        return new ApiException(403, "FORBIDDEN", "Accès refusé.");
    }

    private record Accounts(User sender, User receiver) {
        User other(long id) { return sender.getId() == id ? receiver : sender; }
    }
}
