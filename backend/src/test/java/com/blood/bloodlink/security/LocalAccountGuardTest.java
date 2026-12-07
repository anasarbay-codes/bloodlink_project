package com.blood.bloodlink.security;

import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalAccountGuardTest {
    private final UserRepository repository = mock(UserRepository.class);
    private final LocalAccountGuard guard = new LocalAccountGuard(repository);

    @Test
    void rejectsUnverifiedOrMistypedEmailBeforeLookingUpAccount() {
        for (Object value : new Object[] {false, "true"}) {
            var jwt = Jwt.withTokenValue("fixture").header("alg", "RS256").subject("alice")
                    .claim("email_verified", value).build();
            assertEquals("EMAIL_NOT_VERIFIED", assertThrows(ApiException.class,
                    () -> guard.activeAccount(jwt)).code());
        }
        verifyNoInteractions(repository);
    }

    @Test
    void checksLocalRoleAndStatusAndIgnoresClerkRole() {
        User local = mock(User.class);
        when(local.getRole()).thenReturn(Role.USER);
        when(local.getId()).thenReturn(5L);
        when(local.getAccountStatus()).thenReturn(AccountStatus.ACTIVE, AccountStatus.ACTIVE, AccountStatus.SUSPENDED);
        when(repository.findByClerkId("alice")).thenReturn(Optional.of(local));
        var jwt = Jwt.withTokenValue("fixture").header("alg", "RS256").subject("alice")
                .claim("email_verified", true).claim("role", "ADMIN").build();
        assertEquals("FORBIDDEN", assertThrows(ApiException.class, () -> guard.requireRole(jwt, Role.ADMIN)).code());
        var actor = guard.requireRole(jwt, Role.USER);
        assertEquals("FORBIDDEN", assertThrows(ApiException.class, () -> guard.requireOwner(actor, 6L)).code());
        assertEquals("ACCOUNT_SUSPENDED", assertThrows(ApiException.class, () -> guard.requireRole(jwt, Role.USER)).code());
    }
}
