package com.dustu.common.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Sayfalı adreslerin ortak parametreleri. Filtresi olan adresin isteği bunu uygular ve iki alanı
 * {@link PageQuery} içindeki gibi yazar; böylece bütün hatalı parametreler birlikte döner.
 */
public interface PageParameters {

    int DEFAULT_SIZE = 20;
    int MAX_SIZE = 100;
    /** Bundan sonrası, veritabanı katmanının satır sınırını aşar. */
    int MAX_PAGE = Integer.MAX_VALUE / MAX_SIZE;

    Integer page();

    Integer size();

    default Pageable toPageable(Sort sort) {
        return PageRequest.of(page() == null ? 0 : page(), size() == null ? DEFAULT_SIZE : size(), sort);
    }
}
