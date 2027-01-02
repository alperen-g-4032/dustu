package com.dustu.common.security;

import java.util.Optional;
import java.util.Set;

/** Her istekte hesabın güncel durumunu ve yetkilerini okur. Kullanıcı modülü uygular. */
public interface AccountLookup {

    record Account(boolean blocked, Set<String> permissions) {
    }

    /** Hesap yoksa ya da silinmişse boş döner. */
    Optional<Account> find(long userId);
}
