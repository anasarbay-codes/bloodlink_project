package com.blood.bloodlink.service;

import com.blood.bloodlink.dto.ApiInput;
import com.blood.bloodlink.dto.DonorDto.*;
import com.blood.bloodlink.dto.PageQuery;
import com.blood.bloodlink.dto.PageResponse;
import com.blood.bloodlink.entity.DonorProfile;
import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.repository.DonorProfileRepository;
import com.blood.bloodlink.repository.UserRepository;
import org.springframework.data.domain.PageImpl;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DonorProfileService {
    private final DonorProfileRepository profiles;
    private final UserRepository users;

    public DonorProfileService(DonorProfileRepository profiles, UserRepository users) {
        this.profiles = profiles;
        this.users = users;
    }

    public Own own(long userId) { return Own.from(profile(userId)); }

    @Transactional
    public Saved save(long userId, Write values) {
        User owner = lockActiveUser(users, userId);
        var existing = profiles.findById(userId);
        if (existing.isPresent()) {
            DonorProfile profile = existing.get();
            profile.replace(values);
            return new Saved(Own.from(profile), false);
        }
        if (values.available() == null) throw ApiInput.invalid();
        return new Saved(Own.from(profiles.save(new DonorProfile(owner, values))), true);
    }

    @Transactional
    public Own availability(long userId, boolean available) {
        lockActiveUser(users, userId);
        DonorProfile profile = profile(userId);
        profile.changeAvailability(available);
        return Own.from(profile);
    }

    @Transactional
    public Own visibility(long userId, boolean published) {
        lockActiveUser(users, userId);
        DonorProfile profile = profile(userId);
        profile.changeVisibility(published);
        return Own.from(profile);
    }

    public PageResponse<View> list(PageQuery query, BloodType bloodType, String city) {
        var pageable = query.toPageRequest("userId");
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            return PageResponse.from(new PageImpl<View>(List.of(), pageable, profiles.countVisible(bloodType, city)));
        }
        return PageResponse.from(profiles.search(bloodType, city, pageable).map(View::from));
    }

    public View detail(long id) {
        return profiles.visible(id).map(View::from).orElseThrow(() ->
                new ApiException(404, "NOT_FOUND", "Ressource introuvable."));
    }

    static User lockActiveUser(UserRepository users, long id) {
        User user = users.lockById(id).orElseThrow(() ->
                new ApiException(403, "ONBOARDING_REQUIRED", "Terminez la configuration de votre compte."));
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(403, "ACCOUNT_SUSPENDED", "Ce compte est suspendu.");
        }
        if (user.getRole() != Role.USER) throw new ApiException(403, "FORBIDDEN", "Accès refusé.");
        return user;
    }

    private DonorProfile profile(long id) {
        return profiles.findById(id).orElseThrow(() ->
                new ApiException(404, "DONOR_PROFILE_NOT_FOUND", "Créez votre profil donneur."));
    }

    public record Saved(Own profile, boolean created) {}
}
