package com.dustu.user.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserStatus;
import com.dustu.user.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Aynı kullanıcının aynı anda gelen değişikliklerini sıraya sokar (docs/03-architecture.md, bölüm 4). */
@Component
class UserLock {

    private final UserRepository users;

    UserLock(UserRepository users) {
        this.users = users;
    }

    /** Kilidi beklerken hesap silinmiş ya da engellenmiş olabilir, bu yüzden durumu yeniden denetler. */
    @Transactional(propagation = Propagation.MANDATORY)
    public User lock(long userId) {
        User user = users.findByIdForUpdate(userId)
                .filter(found -> found.getStatus() != UserStatus.DELETED)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED));
        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new ApiException(ErrorCode.ACCOUNT_BLOCKED);
        }
        return user;
    }
}
