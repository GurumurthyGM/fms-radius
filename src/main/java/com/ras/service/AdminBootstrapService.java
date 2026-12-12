package com.ras.service;

import com.ras.config.RasProperties;
import com.ras.entity.AdminRole;
import com.ras.entity.AdminUser;
import com.ras.repository.AdminUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Creates the first ADMIN account from {@code ras.admin.bootstrap-*} when the
 * admin_user table is empty. Safe with several nodes starting at once: the
 * unique username index lets exactly one insert win.
 */
@Service
public class AdminBootstrapService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);

    private final AdminUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final RasProperties.Admin settings;

    public AdminBootstrapService(AdminUserRepository repository, PasswordEncoder passwordEncoder,
                                 RasProperties properties) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.settings = properties.admin();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        String password = settings.bootstrapPassword();
        if (password == null || password.isBlank()) {
            log.warn("No admin users exist and ras.admin.bootstrap-password is not set: nobody can log in.");
            return;
        }
        try {
            repository.save(new AdminUser(settings.bootstrapUsername(), passwordEncoder.encode(password), AdminRole.ADMIN));
            log.info("Bootstrap admin user '{}' created", settings.bootstrapUsername());
        } catch (DataIntegrityViolationException e) {
            log.info("Bootstrap admin already created by another node");
        }
    }
}
