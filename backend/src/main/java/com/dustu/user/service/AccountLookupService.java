package com.dustu.user.service;

import com.dustu.common.security.AccountLookup;
import com.dustu.user.entity.UserStatus;
import com.dustu.user.repository.UserRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
class AccountLookupService implements AccountLookup {

    private final UserRepository users;

    AccountLookupService(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<Account> find(long userId) {
        return users.findStatus(userId)
                .filter(status -> status != UserStatus.DELETED)
                .map(status -> new Account(status == UserStatus.BLOCKED, users.findPermissionCodes(userId)));
    }
}
