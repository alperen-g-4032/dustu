package com.dustu.user.service;

import com.dustu.user.entity.User;
import com.dustu.user.repository.UserRepository;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Diğer modüllerin gösterdiği kullanıcı adları. */
@Service
public class UserNames {

    private static final String DELETED_USER = "Silinmiş kullanıcı";

    private final UserRepository users;

    UserNames(UserRepository users) {
        this.users = users;
    }

    /** Silinen hesabın adı boştur, yerine "Silinmiş kullanıcı" döner (K-03). */
    @Transactional(readOnly = true)
    public Map<Long, String> find(Collection<Long> userIds) {
        return users.findAllById(userIds).stream().collect(Collectors.toMap(User::getId,
                user -> user.getFullName() == null ? DELETED_USER : user.getFullName()));
    }
}
