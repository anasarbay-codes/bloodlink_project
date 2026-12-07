package com.blood.bloodlink.ops;

import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.*;
import org.springframework.web.context.ConfigurableWebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminProvisioningCommandTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PlatformTransactionManager tx = mock(PlatformTransactionManager.class);
    private final DefaultApplicationArguments args = new DefaultApplicationArguments();

    @Test
    void promotesOnlyTargetThenRepeatsWithoutChangingIt() {
        var context = mock(ConfigurableApplicationContext.class);
        var user = mock(User.class);
        when(user.getAccountStatus()).thenReturn(AccountStatus.ACTIVE);
        when(user.getRole()).thenReturn(Role.USER, Role.ADMIN);
        when(user.getId()).thenReturn(42L);
        when(users.findByClerkId("fixture")).thenReturn(Optional.of(user));
        when(tx.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        when(users.promote(42L, Role.USER, Role.ADMIN, AccountStatus.ACTIVE)).thenReturn(1);
        var command = new AdminProvisioningCommand(users, context, tx, "fixture");
        command.run(args);
        command.run(args);
        verify(users, times(1)).promote(42L, Role.USER, Role.ADMIN, AccountStatus.ACTIVE);
        verify(context, times(2)).close();
    }

    @Test
    void refusesWebContextBeforeTouchingDatabase() {
        var command = new AdminProvisioningCommand(users, mock(ConfigurableWebApplicationContext.class), tx, "fixture");
        assertThrows(IllegalStateException.class, () -> command.run(args));
        verifyNoInteractions(users, tx);
    }

    @Test
    void refusesAbsentAndSuspendedTargets() {
        var context = mock(ConfigurableApplicationContext.class);
        var suspended = mock(User.class);
        when(suspended.getAccountStatus()).thenReturn(AccountStatus.SUSPENDED);
        when(tx.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        when(users.findByClerkId("fixture")).thenReturn(Optional.empty(), Optional.of(suspended));
        var command = new AdminProvisioningCommand(users, context, tx, "fixture");
        assertThrows(IllegalStateException.class, () -> command.run(args));
        assertThrows(IllegalStateException.class, () -> command.run(args));
        verify(users, never()).promote(anyLong(), any(), any(), any());
        verifyNoInteractions(context);
    }
}
