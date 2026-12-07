package com.blood.bloodlink.security;

import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.repository.UserRepository;
import java.util.Optional;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class LocalAccountGuard {
    private final UserRepository users;

    public LocalAccountGuard(UserRepository users) { this.users = users; }

    public Optional<User> activeAccount(Jwt jwt) {
        if (!Boolean.TRUE.equals(jwt.getClaims().get("email_verified"))) {
            throw new ApiException(403, "EMAIL_NOT_VERIFIED", "Vérifiez votre adresse email.");
        }
        return users.findByClerkId(jwt.getSubject()).map(user -> {
            if (user.getAccountStatus() != AccountStatus.ACTIVE) {
                throw new ApiException(403, "ACCOUNT_SUSPENDED", "Ce compte est suspendu.");
            }
            return user;
        });
    }

    public User requireRole(Jwt jwt, Role role) {
        User user = activeAccount(jwt).orElseThrow(() ->
                new ApiException(403, "ONBOARDING_REQUIRED", "Terminez la configuration de votre compte."));
        if (user.getRole() != role) {
            throw forbidden();
        }
        return user;
    }

    public void requireOwner(User actor, long ownerId) {
        if (actor.getId() != ownerId) {
            throw forbidden();
        }
    }

    private ApiException forbidden() {
        return new ApiException(403, "FORBIDDEN", "Accès refusé.");
    }
}
