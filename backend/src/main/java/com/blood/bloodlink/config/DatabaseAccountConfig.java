package com.blood.bloodlink.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
class DatabaseAccountConfig {
    @Bean
    static BeanFactoryPostProcessor requireDedicatedDatabaseAccount(Environment environment) {
        return factory -> {
            String username = environment.getRequiredProperty("spring.datasource.username").strip();
            String migrationUser = environment.getProperty("spring.flyway.user", username).strip();
            if (username.isEmpty() || username.equalsIgnoreCase("root") || migrationUser.equalsIgnoreCase("root")) {
                throw new IllegalStateException("Configurer un compte MySQL dédié avec DB_USERNAME.");
            }
            if (environment.matchesProfiles("test")) {
                String url = environment.getRequiredProperty("spring.datasource.url");
                if (!url.matches("jdbc:mysql://(?:localhost|127\\.0\\.0\\.1)(?::[0-9]+)?/bloodlink_auth_test")
                        || !"bloodlink_test".equals(username)
                        || environment.containsProperty("spring.flyway.url")
                        || environment.containsProperty("spring.flyway.user")
                        || environment.containsProperty("spring.datasource.hikari.jdbc-url")
                        || environment.containsProperty("spring.datasource.jndi-name")) {
                    throw new IllegalStateException("Les tests exigent bloodlink_auth_test en local et bloodlink_test.");
                }
            }
        };
    }
}
