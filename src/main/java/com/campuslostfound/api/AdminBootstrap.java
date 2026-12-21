package com.campuslostfound.api;

import com.campuslostfound.dao.UserDAO;
import com.campuslostfound.model.Admin;
import com.campuslostfound.model.User;
import com.campuslostfound.service.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private final UserDAO users;
    private final String email;
    private final String password;
    private final String name;

    public AdminBootstrap(UserDAO users,
                          @Value("${WEB_BOOTSTRAP_ADMIN_EMAIL:}") String email,
                          @Value("${WEB_BOOTSTRAP_ADMIN_PASSWORD:}") String password,
                          @Value("${WEB_BOOTSTRAP_ADMIN_NAME:Campus Administrator}") String name) {
        this.users=users; this.email=email; this.password=password; this.name=name;
    }

    @Override public void run(ApplicationArguments args) {
        // Nothing here may stop the application from starting. A misconfigured or
        // missing administrator is a degraded feature, not a reason to serve nothing:
        // an exception out of this method aborts startup and the host returns 5xx on
        // every path, which is far worse than a site with no administrator.
        boolean noEmail = email == null || email.isBlank();
        boolean noPassword = password == null || password.isBlank();

        if (noEmail && noPassword) {
            log.warn("No administrator is configured. Set WEB_BOOTSTRAP_ADMIN_EMAIL and WEB_BOOTSTRAP_ADMIN_PASSWORD (16 characters or more) and restart to create one. The site is running without an administrator.");
            return;
        }
        if (noEmail) {
            log.error("WEB_BOOTSTRAP_ADMIN_EMAIL is missing while WEB_BOOTSTRAP_ADMIN_PASSWORD is set, so no administrator was created. Set both and restart. The site is running without an administrator.");
            return;
        }
        if (noPassword || password.length() < 16) {
            log.error("WEB_BOOTSTRAP_ADMIN_PASSWORD is {} characters but at least 16 are required, so no administrator was created for {}. Set a password of 16 characters or more and restart. The site is running without an administrator.",
                    noPassword ? 0 : password.length(), email.trim().toLowerCase());
            return;
        }
        String normalized=email.trim().toLowerCase();
        String hash=PasswordHasher.encode(password);
        try {
            User existing=users.findByEmail(normalized).orElse(null);
            if (existing == null) {
                users.create(new Admin(name, normalized, hash, "Campus Administration"));
                log.info("Bootstrap administrator created for {}.", normalized);
            } else if (users.configureBootstrapAdmin(existing.getUserId(), hash)) {
                log.info("Bootstrap administrator updated for {}.", normalized);
            } else {
                log.error("Could not configure the bootstrap administrator for {}. The account was left unchanged; sign in with an existing administrator and check the users table.", normalized);
            }
        } catch (RuntimeException ex) {
            log.error("Bootstrap administrator setup skipped because the database could not be reached: {}. "
                    + "The application is still starting and will keep serving requests. Restart the service once the database is reachable to create or update the administrator.",
                    ex.getMessage(), ex);
        }
    }
}
