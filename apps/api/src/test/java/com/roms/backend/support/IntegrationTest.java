package com.roms.backend.support;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.mssqlserver.MSSQLServerContainer;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Chạy toàn bộ app với SQL Server thật (một container dùng chung). Không có Docker thì bỏ qua. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIf(value = "com.roms.backend.support.IntegrationTest#dockerAvailable", disabledReason = "Docker is not running")
public abstract class IntegrationTest {

    private static final MSSQLServerContainer DB =
            new MSSQLServerContainer("mcr.microsoft.com/mssql/server:2022-latest").acceptLicense();

    @Autowired
    protected MockMvc mvc;

    public static boolean dockerAvailable() {
        return DockerClientFactory.instance().isDockerAvailable();
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        DB.start();
        registry.add("spring.datasource.url", DB::getJdbcUrl);
        registry.add("spring.datasource.username", DB::getUsername);
        registry.add("spring.datasource.password", DB::getPassword);
    }

    /** Kết quả gọi API. */
    protected record Result(int status, String body) {
        public <T> T get(String path) {
            return JsonPath.read(body, "$.data" + path);
        }

        public long id(String path) {
            return ((Number) get(path)).longValue();
        }
    }

    protected Result call(HttpMethod method, String url, String token, String json) {
        try {
            MockHttpServletRequestBuilder builder = request(method, url);
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            if (json != null) {
                builder.contentType(MediaType.APPLICATION_JSON).content(json);
            }
            MvcResult result = mvc.perform(builder).andReturn();
            return new Result(result.getResponse().getStatus(),
                    result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    protected Result get(String url, String token) {
        return call(HttpMethod.GET, url, token, null);
    }

    protected Result post(String url, String token, String json) {
        return call(HttpMethod.POST, url, token, json);
    }

    protected Result patch(String url, String token, String json) {
        return call(HttpMethod.PATCH, url, token, json);
    }

    protected String login(String username, String password) {
        return post("/api/auth/login", null,
                "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)).get(".accessToken");
    }

    protected String admin() {
        return login("admin", "Admin@123");
    }

    protected String waiter() {
        return login("waiter", "Waiter@123");
    }

    protected String kitchen() {
        return login("kitchen", "Kitchen@123");
    }

    protected record TestTable(long id, String qrToken) {
    }

    /** Mỗi test dùng bàn riêng để không ảnh hưởng lẫn nhau. */
    protected TestTable newTable() {
        Result result = post("/api/tables", admin(),
                "{\"tableNumber\":\"T-%s\",\"capacity\":4}".formatted(UUID.randomUUID().toString().substring(0, 8)));
        String url = result.get(".qrUrl");
        return new TestTable(result.id(".id"), url.substring(url.lastIndexOf('/') + 1));
    }

    protected long newFood(String name, long price) {
        long categoryId = get("/api/categories", null).id("[0].id");
        return post("/api/foods", admin(), foodJson(name, price, categoryId, "AVAILABLE")).id(".id");
    }

    protected static String foodJson(String name, long price, long categoryId, String status) {
        return "{\"name\":\"%s\",\"price\":%d,\"categoryId\":%d,\"status\":\"%s\"}"
                .formatted(name, price, categoryId, status);
    }

    protected String openSession(TestTable table) {
        return post("/api/guest/tables/" + table.qrToken() + "/session", null, null).get(".sessionToken");
    }

    protected static String guestOrderJson(String session, UUID requestId, long foodId, int quantity) {
        return """
                {"sessionToken":"%s","clientRequestId":"%s","items":[{"foodId":%d,"quantity":%d,"note":"Không cay"}]}
                """.formatted(session, requestId, foodId, quantity);
    }

    protected Result guestOrder(String session, long foodId, int quantity) {
        return post("/api/guest/orders", null, guestOrderJson(session, UUID.randomUUID(), foodId, quantity));
    }

    protected Result setStatus(long orderId, String token, String status) {
        return patch("/api/orders/" + orderId + "/status", token, "{\"status\":\"" + status + "\"}");
    }

    protected void serve(long orderId) {
        String kitchen = kitchen();
        setStatus(orderId, kitchen, "CONFIRMED");
        setStatus(orderId, kitchen, "PREPARING");
        setStatus(orderId, kitchen, "READY");
        setStatus(orderId, waiter(), "SERVED");
    }

    protected String tableStatus(TestTable table) {
        return get("/api/tables/" + table.id(), waiter()).get(".status");
    }
}
