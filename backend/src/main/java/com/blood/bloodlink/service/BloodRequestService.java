package com.blood.bloodlink.service;

import com.blood.bloodlink.dto.BloodRequestDto.*;
import com.blood.bloodlink.dto.PageResponse;
import com.blood.bloodlink.entity.BloodRequest;
import com.blood.bloodlink.enums.RequestStatus;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.repository.BloodRequestRepository;
import com.blood.bloodlink.repository.UserRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BloodRequestService {
    private final BloodRequestRepository requests;
    private final UserRepository users;

    public BloodRequestService(BloodRequestRepository requests, UserRepository users) {
        this.requests = requests;
        this.users = users;
    }

    @Transactional
    public RequestOwn create(long requesterId, RequestWrite values) {
        var requester = DonorProfileService.lockActiveUser(users, requesterId);
        return RequestOwn.from(requests.save(new BloodRequest(requester, values)));
    }

    public PageResponse<RequestView> list(Search search) {
        var pageable = search.page().toPageRequest("id");
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            long count = requests.countVisible(search.bloodType(), search.city(), search.urgencyLevel());
            return PageResponse.from(new PageImpl<RequestView>(List.of(), pageable, count));
        }
        return PageResponse.from(requests.search(search.bloodType(), search.city(), search.urgencyLevel(), pageable)
                .map(RequestView::from));
    }

    public PageResponse<RequestOwn> listOwned(long requesterId, Search search) {
        var pageable = search.page().toPageRequest("id");
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            long count = requests.countOwned(requesterId, search.bloodType(), search.city(), search.urgencyLevel());
            return PageResponse.from(new PageImpl<RequestOwn>(List.of(), pageable, count));
        }
        return PageResponse.from(requests.searchOwned(requesterId, search.bloodType(), search.city(),
                search.urgencyLevel(), pageable).map(RequestOwn::from));
    }

    public Detail detail(long actorId, long id) {
        var request = requests.findReadable(id, actorId).orElseThrow(BloodRequestService::notFound);
        return request.getRequester().getId() == actorId ? RequestOwn.from(request) : RequestView.from(request);
    }

    @Transactional
    public RequestOwn replace(long requesterId, long id, RequestWrite values) {
        var request = lockOpenOwned(requesterId, id);
        request.replace(values);
        return RequestOwn.from(request);
    }

    @Transactional
    public RequestOwn finish(long requesterId, long id, RequestStatusPatch patch) {
        var request = lockOpenOwned(requesterId, id);
        request.finish(patch.status());
        requests.cancelPendingInteractions(id, LocalDateTime.ofInstant(request.getUpdatedAt(), ZoneOffset.UTC));
        return RequestOwn.from(request);
    }

    private BloodRequest lockOpenOwned(long requesterId, long id) {
        // Match moderation and future interaction writes: lock the account before the request row.
        DonorProfileService.lockActiveUser(users, requesterId);
        var request = requests.lockOwned(id, requesterId).orElseThrow(BloodRequestService::notFound);
        if (request.getStatus() != RequestStatus.OPEN) {
            throw new ApiException(409, "INVALID_TRANSITION", "Cette annonce n’est plus ouverte.");
        }
        return request;
    }

    private static ApiException notFound() {
        return new ApiException(404, "NOT_FOUND", "Ressource introuvable.");
    }
}
