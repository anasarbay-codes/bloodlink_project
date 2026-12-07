package com.blood.bloodlink.ops;

import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.repository.UserRepository;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;

@Component
@ConditionalOnProperty(name = "app.admin.bootstrap.enabled", havingValue = "true")
public class AdminProvisioningCommand implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(AdminProvisioningCommand.class);
    private final UserRepository users;
    private final ConfigurableApplicationContext context;
    private final TransactionTemplate transactions;
    private final String subject;

    public AdminProvisioningCommand(UserRepository users, ConfigurableApplicationContext context,
                                   PlatformTransactionManager manager,
                                   @Value("${app.admin.bootstrap.clerk-id:}") String subject) {
        this.users = users;
        this.context = context;
        this.transactions = new TransactionTemplate(manager);
        this.subject = subject;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (context instanceof WebApplicationContext || subject.isBlank()) {
            throw new IllegalStateException("Le provisionnement exige un mode non web et une identité vérifiée.");
        }
        Long id = transactions.execute(status -> {
            var user = users.findByClerkId(subject).filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE)
                    .orElseThrow(() -> new IllegalStateException("Le compte cible doit exister et être actif."));
            if (user.getRole() == Role.USER && users.promote(user.getId(), Role.USER, Role.ADMIN, AccountStatus.ACTIVE) != 1) {
                throw new IllegalStateException("Le compte cible a changé pendant le provisionnement.");
            }
            return user.getId();
        });
        LOG.info("Provisionnement ADMIN confirmé pour le compte local {} par l’opérateur du processus.", id);
        context.close();
    }
}
