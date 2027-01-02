package com.dustu.role;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class RolePermissionSeedIT extends IntegrationTest {

    private static final List<String> ROLES = List.of("CUSTOMER", "SELLER", "ADMIN");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Roller ve açıklamaları dokümandaki gibidir")
    void seedsRoles() {
        assertThat(jdbcTemplate.queryForList("SELECT name || ' ' || description FROM roles ORDER BY id", String.class))
                .containsExactly("CUSTOMER Müşteri", "SELLER Satıcı", "ADMIN Yönetici");
    }

    @Test
    @DisplayName("K-25: 36 yetki ve rollere dağılımı docs/04-auth.md tablosuyla birebir aynıdır")
    void seedsPermissionTable() throws IOException {
        List<String> permissions = new ArrayList<>();
        List<String> grants = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of("../docs/04-auth.md"))) {
            // | `KOD` | Açıklama | CUSTOMER | SELLER | ADMIN |
            String[] cells = line.split("\\|", -1);
            if (cells.length != 7 || !cells[1].strip().matches("`[A-Z_]+`")) {
                continue;
            }
            String code = cells[1].strip().replace("`", "");
            permissions.add(code + " " + cells[2].strip());
            for (int i = 0; i < ROLES.size(); i++) {
                if (cells[3 + i].strip().equals("✓")) {
                    grants.add(ROLES.get(i) + " " + code);
                }
            }
        }

        assertThat(permissions).hasSize(36);
        assertThat(jdbcTemplate.queryForList("SELECT code || ' ' || description FROM permissions", String.class))
                .containsExactlyInAnyOrderElementsOf(permissions);
        assertThat(jdbcTemplate.queryForList("""
                SELECT r.name || ' ' || p.code
                FROM role_permissions rp
                JOIN roles r ON r.id = rp.role_id
                JOIN permissions p ON p.id = rp.permission_id""", String.class))
                .containsExactlyInAnyOrderElementsOf(grants);
    }
}
