package com.dustu.common;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ConstraintErrors;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.web.LocationDto;
import com.dustu.common.web.PageParameters;
import com.dustu.common.web.PageResponse;
import com.dustu.common.web.Patch;
import com.dustu.common.web.Untrimmed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.validator.constraints.Range;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Ortak kuralları denemek için örnek adresler. Yalnızca bunu içe aktaran testte açılır. */
@TestComponent
@RestController
@RequestMapping("/test")
class CommonTestController {

    enum Color { RED, BLUE }

    record Sample(
            @NotNull @Size(max = 10) @Pattern(regexp = "[a-z ]*", message = "INVALID_VALUE") String name,
            @NotNull Color color,
            @Range(min = 1, max = 5) Integer rating,
            @Valid LocationDto location,
            List<@NotNull Long> ids,
            @Untrimmed String password) {
    }

    record SamplePatch(Patch<@NotNull @Size(max = 10) String> name, Patch<String> note) {
    }

    record Filter(
            @Range(min = 0, max = MAX_PAGE, message = "INVALID_VALUE") Integer page,
            @Range(min = 1, max = MAX_SIZE) Integer size,
            @Size(max = 5) String q,
            Color color) implements PageParameters {
    }

    private final JdbcTemplate jdbcTemplate;

    CommonTestController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Bean
    static ConstraintErrors testConstraints() {
        return new ConstraintErrors(Map.of("ck_common_test_known", ErrorCode.METHOD_NOT_ALLOWED));
    }

    @PostMapping
    Sample create(@Valid @RequestBody Sample sample) {
        return sample;
    }

    @PatchMapping
    Map<String, Object> patch(@Valid @RequestBody SamplePatch patch) {
        Map<String, Object> sent = new HashMap<>();
        patch.name().ifPresent(value -> sent.put("name", value));
        patch.note().ifPresent(value -> sent.put("note", value));
        return sent;
    }

    @GetMapping("/{id}")
    long get(@PathVariable long id) {
        throw new ApiException(ErrorCode.NOT_FOUND);
    }

    @GetMapping("/list")
    PageResponse<String> list(@Valid Filter filter) {
        return PageResponse.of(Page.empty(filter.toPageable(Sort.unsorted())));
    }

    @GetMapping("/param")
    String param(@RequestParam @Range(min = 1, max = 5) int value) {
        return "" + value;
    }

    @GetMapping("/unexpected")
    void unexpected() {
        throw new IllegalStateException("gizli ayrıntı");
    }

    @GetMapping("/constraint/{name}")
    void constraint(@PathVariable String name) {
        jdbcTemplate.execute("""
                DO $$ BEGIN
                  RAISE EXCEPTION 'gizli ayrıntı' USING ERRCODE = 'check_violation', CONSTRAINT = '%s';
                END $$""".formatted(name));
    }
}
