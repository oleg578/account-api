package org.devcorner.accountapi.pagination;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Needs the PostgreSQL container; every test rolls back its changes.
 */
@SpringBootTest(properties = "spring.kafka.admin.auto-create=false")
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class CursorPaginationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private long accountId;

    @BeforeEach
    void insertAccounts() {
        for (int i = 0; i < 7; i++) {
            accountId = insertAccount("cursor-test-" + i);
        }
    }

    @Test
    void walksAllAccountsInIdOrder() throws Exception {
        assertThat(walk("/accounts/detail", 3, "id"))
                .isEqualTo(jdbc.queryForList("select id from accounts order by id", Long.class));
    }

    @Test
    void summaryHasNoIdButCanBeWalked() throws Exception {
        mvc.perform(get("/accounts")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].id").doesNotExist());
        assertThat(walk("/accounts", 3, "email"))
                .isEqualTo(jdbc.queryForList("select email from accounts order by id", String.class));
    }

    @Test
    void walksLoginsWithEqualTimestamps() throws Exception {
        // ids deliberately don't follow logged_at; each timestamp is shared by several rows
        for (int i = 0; i < 9; i++) {
            jdbc.update("""
                    insert into login_history (account_id, url, logged_at)
                    values (?, 'u', timestamptz '2026-01-01 00:00:00.123456Z' + make_interval(days => ?))""",
                    accountId, i % 2);
        }
        List<Long> expected = jdbc.queryForList(
                "select id from login_history where account_id = ? order by logged_at desc, id desc",
                Long.class, accountId);
        assertThat(expected).hasSize(9);
        assertThat(walk("/accounts/" + accountId + "/logins", 2, "id")).isEqualTo(expected);
        // a page size that divides the total must not produce an empty trailing page
        assertThat(walk("/accounts/" + accountId + "/logins", 3, "id")).isEqualTo(expected);
    }

    @Test
    void changesBeforeTheCursorDontShiftTheNextPage() throws Exception {
        String first = fetch("/accounts/detail", 3, null);
        List<Long> all = jdbc.queryForList("select id from accounts order by id", Long.class);
        jdbc.update("delete from accounts where id = ?", all.get(2)); // the row the cursor points at

        List<Number> ids = JsonPath.read(fetch("/accounts/detail", 3, JsonPath.read(first, "$.nextCursor")), "$.items[*].id");
        assertThat(ids).extracting(Number::longValue).isEqualTo(all.subList(3, 6));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/accounts", "/accounts/detail", "/accounts/1/logins"})
    void rejectsBadParameters(String path) throws Exception {
        mvc.perform(get(path).param("cursor", "%%%")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid cursor"));
        for (String size : List.of("0", "101")) {
            mvc.perform(get(path).param("size", size)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.statusCode").value(400))
                    .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Validation error: size - ")));
        }
    }

    private long insertAccount(String name) {
        return jdbc.queryForObject("insert into accounts (name, email) values (?, ?) returning id",
                Long.class, name, name + "@example.com");
    }

    private List<Object> walk(String path, int size, String field) throws Exception {
        List<Object> seen = new ArrayList<>();
        String cursor = null;
        do {
            String page = fetch(path, size, cursor);
            List<Object> values = JsonPath.read(page, "$.items[*]." + field);
            assertThat(values).isNotEmpty().hasSizeLessThanOrEqualTo(size);
            values.forEach(v -> seen.add(v instanceof Number n ? n.longValue() : v));
            cursor = JsonPath.read(page, "$.nextCursor");
            assertThat(JsonPath.<Boolean>read(page, "$.hasNext")).isEqualTo(cursor != null);
        } while (cursor != null);
        return seen;
    }

    private String fetch(String path, int size, String cursor) throws Exception {
        var request = get(path).param("size", String.valueOf(size));
        if (cursor != null) {
            request.param("cursor", cursor);
        }
        return mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }
}
