package com.dustu.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PageResponseTest {

    @Test
    @DisplayName("Sayfa gönderilmezse 0 ve 20 kullanılır")
    void usesDefaults() {
        Pageable pageable = new PageQuery(null, null).toPageable(Sort.by("id"));

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(20);
        assertThat(pageable.getSort()).isEqualTo(Sort.by("id"));
    }

    @Test
    @DisplayName("Sayfa yanıtı toplamları taşır")
    void carriesTotals() {
        Pageable pageable = new PageQuery(1, 2).toPageable(Sort.unsorted());

        assertThat(PageResponse.of(new PageImpl<>(List.of("c", "d"), pageable, 5)))
                .isEqualTo(new PageResponse<>(List.of("c", "d"), 1, 2, 5, 3));
    }
}
