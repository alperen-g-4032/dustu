package com.dustu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Tabloların kısıtlarını deneyen testlerin ortak yanı. */
public abstract class DatabaseTest extends IntegrationTest {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected void expectRejected(String constraint, String sql, Object... args) {
        DataAccessException error =
                catchThrowableOfType(DataAccessException.class, () -> jdbcTemplate.update(sql, args));

        assertThat(error).as("reddedilmedi").isNotNull();
        assertThat(((PSQLException) error.getMostSpecificCause()).getServerErrorMessage().getConstraint())
                .isEqualTo(constraint);
    }
}
