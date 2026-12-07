package com.blood.bloodlink.service;

import com.blood.bloodlink.dto.*;
import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.repository.UserRepository;
import com.blood.bloodlink.security.LocalAccountGuard;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class UserService {
    public record OnboardingResult(UserResponse user, boolean created) {}
    private final UserRepository users;
    private final LocalAccountGuard guard;
    private final TransactionTemplate creation;

    public UserService(UserRepository users, LocalAccountGuard guard, PlatformTransactionManager manager) {
        this.users = users;
        this.guard = guard;
        this.creation = new TransactionTemplate(manager);
        this.creation.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public UserResponse me(Jwt jwt) {
        return guard.activeAccount(jwt).map(UserResponse::from).orElseThrow(() ->
                new ApiException(404, "PROFILE_NOT_FOUND", "Configurez votre compte."));
    }

    public OnboardingResult onboard(Jwt jwt, OnboardingRequest request) {
        var existing = guard.activeAccount(jwt);
        if (existing.isPresent()) return new OnboardingResult(UserResponse.from(existing.get()), false);
        try {
            UserResponse created = creation.execute(status -> UserResponse.from(users.saveAndFlush(
                    new User(jwt.getSubject(), request.displayName(), request.activeMode()))));
            return new OnboardingResult(created, true);
        } catch (DataIntegrityViolationException conflict) {
            return guard.activeAccount(jwt).map(user -> new OnboardingResult(UserResponse.from(user), false))
                    .orElseThrow(() -> conflict);
        }
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public UserResponse changeMode(Jwt jwt, ModeRequest request) {
        guard.requireRole(jwt, Role.USER);
        users.changeMode(jwt.getSubject(), request.activeMode(), Role.USER, AccountStatus.ACTIVE);
        return UserResponse.from(guard.requireRole(jwt, Role.USER));
    }
}
