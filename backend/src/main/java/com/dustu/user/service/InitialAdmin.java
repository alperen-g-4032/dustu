package com.dustu.user.service;

import com.dustu.role.entity.RoleName;
import com.dustu.role.service.RoleService;
import com.dustu.user.dto.RegisterRequest;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserStatus;
import com.dustu.user.repository.UserRepository;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Etkin yönetici yoksa açılışta bir tane oluşturur. */
@Component
class InitialAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialAdmin.class);

    private final AdminProperties properties;
    private final UserRepository users;
    private final RoleService roles;
    private final PasswordEncoder passwords;
    private final Validator validator;

    InitialAdmin(AdminProperties properties, UserRepository users, RoleService roles, PasswordEncoder passwords,
            Validator validator) {
        this.properties = properties;
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.validator = validator;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createIfMissing(properties);
    }

    void createIfMissing(AdminProperties admin) {
        if (users.existsByRoleAndStatus(RoleName.ADMIN, UserStatus.ACTIVE)) {
            return;
        }
        if (!validator.validateValue(RegisterRequest.class, "email", admin.email()).isEmpty()
                || !validator.validateValue(RegisterRequest.class, "password", admin.password()).isEmpty()) {
            log.error("Yönetici oluşturulamadı: ADMIN_EMAIL ya da ADMIN_PASSWORD eksik veya kurallara uymuyor.");
            return;
        }
        String email = Emails.normalize(admin.email());
        if (users.existsByEmail(email)) {
            log.error("Yönetici oluşturulamadı: ADMIN_EMAIL başka bir hesapta kayıtlı, o hesaba yetki verilmedi.");
            return;
        }
        User user = new User("Yönetici", email, passwords.encode(admin.password()));
        user.getRoles().add(roles.get(RoleName.ADMIN));
        users.save(user);
        log.info("İlk yönetici hesabı oluşturuldu.");
    }
}
