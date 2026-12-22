package com.roms.backend.auth;

import com.roms.backend.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityIT extends IntegrationTest {

    @Test
    void rolesAreEnforced() {
        for (String url : List.of("/api/users", "/api/tables", "/api/orders", "/api/admin/foods", "/api/payments",
                "/api/service-requests", "/api/admin/reports/summary?from=2026-01-01&to=2026-01-01")) {
            assertThat(get(url, null).status()).as("anonymous " + url).isEqualTo(401);
        }
        assertThat(get("/api/users", waiter()).status()).isEqualTo(403);
        assertThat(get("/api/payments", waiter()).status()).isEqualTo(403);
        assertThat(get("/api/tables", kitchen()).status()).isEqualTo(403);
        assertThat(post("/api/tables", waiter(), "{\"tableNumber\":\"X\",\"capacity\":1}").status()).isEqualTo(403);
        assertThat(get("/api/users", admin()).status()).isEqualTo(200);

        TestTable table = newTable();
        long order = guestOrder(openSession(table), newFood("Món phân quyền", 1_000), 1).id(".id");
        assertThat(setStatus(order, null, "CONFIRMED").status()).isEqualTo(401);
        assertThat(setStatus(order, waiter(), "CONFIRMED").status()).isEqualTo(403);
        assertThat(setStatus(order, kitchen(), "SERVED").status()).isEqualTo(403);
        assertThat(setStatus(order, admin(), "COMPLETED").status()).isEqualTo(400);
    }

    @Test
    void publicEndpointsAndDocsWork() {
        assertThat(get("/api/foods?keyword=pho", null).<String>get(".content[0].name")).startsWith("Phở");
        assertThat(get("/api/foods?keyword=%25", null).<List<?>>get(".content")).isEmpty();
        assertThat(get("/v3/api-docs", null).status()).isEqualTo(200);
        assertThat(get("/api/guest/khong-ton-tai", null).status()).isEqualTo(404);
        assertThat(post("/api/auth/login", null, "{\"username\":\"admin\",\"password\":\"sai\"}").status())
                .isEqualTo(401);
    }

    @Test
    void logoutLockAndPasswordChangeInvalidateTokens() {
        String username = "nv" + UUID.randomUUID().toString().substring(0, 8);
        String body = "\"password\":\"Matkhau@1\",\"fullName\":\"Nhân viên\",\"roles\":[\"WAITER\"]}";
        Result created = post("/api/users", admin(), "{\"username\":\"" + username + "\"," + body);
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.body()).doesNotContain("password");
        assertThat(post("/api/users", admin(), "{\"username\":\"" + username + "\"," + body).status()).isEqualTo(409);
        String userUrl = "/api/users/" + created.id(".id");

        String token = login(username, "Matkhau@1");
        String other = login(username, "Matkhau@1");
        assertThat(post("/api/auth/logout", token, null).status()).isEqualTo(200);
        assertThat(get("/api/auth/me", token).status()).isEqualTo(401);
        assertThat(get("/api/auth/me", other).status()).as("thiết bị khác vẫn đăng nhập").isEqualTo(200);

        patch(userUrl + "/lock", admin(), null);
        assertThat(get("/api/auth/me", other).status()).isEqualTo(401);
        patch(userUrl + "/unlock", admin(), null);
        assertThat(get("/api/auth/me", other).status()).isEqualTo(200);

        call(org.springframework.http.HttpMethod.PUT, userUrl, admin(), "{" + body);
        assertThat(get("/api/auth/me", other).status()).isEqualTo(401);
    }

    @Test
    void adminCannotLockThemself() {
        String token = admin();
        long id = get("/api/auth/me", token).id(".id");
        assertThat(patch("/api/users/" + id + "/lock", token, null).status()).isEqualTo(400);
    }
}
