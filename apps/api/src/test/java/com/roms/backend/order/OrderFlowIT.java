package com.roms.backend.order;

import com.roms.backend.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class OrderFlowIT extends IntegrationTest {

    @Test
    void guestOrderGoesThroughKitchenWaiterAndCashPayment() {
        TestTable table = newTable();
        long food = newFood("Phở thử nghiệm", 50_000);
        assertThat(tableStatus(table)).isEqualTo("AVAILABLE");

        String session = openSession(table);
        assertThat(openSession(table)).as("quét lại vẫn cùng lượt").isEqualTo(session);
        assertThat(tableStatus(table)).isEqualTo("OCCUPIED");

        Result order = guestOrder(session, food, 2);
        assertThat(order.status()).isEqualTo(201);
        assertThat(order.<String>get(".items[0].note")).isEqualTo("Không cay");
        assertThat(((Number) order.get(".totalAmount")).longValue()).isEqualTo(100_000);
        assertThat(order.<Object>get(".createdByName")).isNull();
        assertThat(tableStatus(table)).isEqualTo("ORDERING");
        long orderId = order.id(".id");

        String kitchen = kitchen();
        String waiter = waiter();
        assertThat(setStatus(orderId, kitchen, "READY").status()).as("bỏ qua bước").isEqualTo(409);
        assertThat(setStatus(orderId, kitchen, "CONFIRMED").status()).isEqualTo(200);
        assertThat(setStatus(orderId, kitchen, "PREPARING").status()).isEqualTo(200);
        assertThat(tableStatus(table)).isEqualTo("FOOD_PREPARING");
        assertThat(setStatus(orderId, waiter, "CANCELLED").status()).as("đang nấu, không hủy").isEqualTo(409);

        String payment = "{\"tableId\":%d,\"method\":\"CASH\"}".formatted(table.id());
        assertThat(post("/api/payments", waiter, payment).status()).as("chưa phục vụ xong").isEqualTo(409);

        assertThat(setStatus(orderId, kitchen, "READY").status()).isEqualTo(200);
        assertThat(tableStatus(table)).isEqualTo("FOOD_READY");
        assertThat(setStatus(orderId, waiter, "SERVED").status()).isEqualTo(200);

        Result created = post("/api/payments", waiter, payment);
        assertThat(created.status()).isEqualTo(201);
        assertThat(tableStatus(table)).isEqualTo("PAYMENT_REQUESTED");
        assertThat(guestOrder(session, food, 1).status()).as("đang thanh toán").isEqualTo(409);

        Result paid = post("/api/payments/" + created.id(".id") + "/confirm", waiter, null);
        assertThat(paid.<String>get(".status")).isEqualTo("PAID");
        assertThat(tableStatus(table)).isEqualTo("AVAILABLE");
        assertThat(setStatus(orderId, waiter, "SERVED").status()).as("order đã hoàn tất").isEqualTo(409);

        // Khách cũ vẫn xem được lượt của mình nhưng không đặt thêm được
        Result old = get("/api/guest/sessions/" + session, null);
        assertThat(old.<String>get(".status")).isEqualTo("CLOSED");
        assertThat(old.<String>get(".orders[0].status")).isEqualTo("COMPLETED");
        assertThat(guestOrder(session, food, 1).status()).isEqualTo(409);

        // Khách sau có lượt mới, không thấy order cũ
        String next = openSession(table);
        assertThat(next).isNotEqualTo(session);
        assertThat(get("/api/guest/sessions/" + next, null).<List<?>>get(".orders")).isEmpty();
    }

    @Test
    void waiterOrderJoinsGuestSession() {
        TestTable table = newTable();
        long food = newFood("Món đặt giúp", 20_000);
        String json = """
                {"tableId":%d,"clientRequestId":"%s","items":[{"foodId":%d,"quantity":1}]}
                """.formatted(table.id(), UUID.randomUUID(), food);

        assertThat(post("/api/orders", kitchen(), json).status()).isEqualTo(403);
        Result order = post("/api/orders", waiter(), json);
        assertThat(order.status()).isEqualTo(201);
        assertThat(order.<String>get(".createdByName")).isEqualTo("Nguyễn Phục Vụ");
        assertThat(tableStatus(table)).isEqualTo("ORDERING");

        Result session = get("/api/guest/sessions/" + openSession(table), null);
        assertThat(session.id(".orders[0].id")).isEqualTo(order.id(".id"));
    }

    @Test
    void sameRequestSentConcurrentlyCreatesOneOrder() {
        TestTable table = newTable();
        long food = newFood("Món gửi trùng", 10_000);
        String session = openSession(table);
        String json = guestOrderJson(session, UUID.randomUUID(), food, 1);

        List<CompletableFuture<Result>> calls = IntStream.range(0, 6)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> post("/api/guest/orders", null, json))).toList();

        assertThat(calls.stream().map(call -> call.join().id(".id")).distinct()).hasSize(1);
        assertThat(get("/api/guest/sessions/" + session, null).<List<?>>get(".orders")).hasSize(1);
    }

    @Test
    void firstScansAtTheSameTimeShareOneSession() {
        TestTable table = newTable();
        List<CompletableFuture<String>> calls = IntStream.range(0, 6)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> openSession(table))).toList();
        assertThat(calls.stream().map(CompletableFuture::join).distinct()).hasSize(1);
    }

    @Test
    void rejectsInvalidOrders() {
        TestTable table = newTable();
        String session = openSession(table);
        long food = newFood("Món sắp hết", 10_000);

        assertThat(guestOrder(session, food, 0).status()).isEqualTo(400);
        assertThat(guestOrder(session, 999_999, 1).status()).isEqualTo(404);
        assertThat(guestOrder(UUID.randomUUID().toString(), food, 1).status()).isEqualTo(404);
        assertThat(post("/api/guest/tables/" + UUID.randomUUID() + "/session", null, null).status()).isEqualTo(404);

        patch("/api/foods/" + food + "/status", admin(), "{\"status\":\"UNAVAILABLE\"}");
        assertThat(guestOrder(session, food, 1).status()).isEqualTo(409);
        assertThat(get("/api/guest/sessions/" + session, null).<List<?>>get(".orders")).isEmpty();
    }

    @Test
    void priceChangeAndDeletionDoNotAffectOldOrders() {
        TestTable table = newTable();
        String session = openSession(table);
        long food = newFood("Món đổi giá", 50_000);
        long categoryId = get("/api/categories", null).id("[0].id");
        guestOrder(session, food, 1);

        call(HttpMethod.PUT, "/api/foods/" + food, admin(), foodJson("Tên mới", 60_000, categoryId, "AVAILABLE"));
        call(HttpMethod.DELETE, "/api/foods/" + food, admin(), null);

        Result result = get("/api/guest/sessions/" + session, null);
        assertThat(result.id(".orders[0].items[0].unitPrice")).isEqualTo(50_000);
        assertThat(result.<String>get(".orders[0].items[0].foodName")).isEqualTo("Món đổi giá");
    }

    @Test
    void itemsCanBeServedOneByOne() {
        TestTable table = newTable();
        long food = newFood("Món lẻ", 10_000);
        Result order = post("/api/guest/orders", null, """
                {"sessionToken":"%s","clientRequestId":"%s","items":[
                  {"foodId":%d,"quantity":1},{"foodId":%d,"quantity":2}]}
                """.formatted(openSession(table), UUID.randomUUID(), food, food));
        long id = order.id(".id");
        String first = "/api/orders/" + id + "/items/" + order.id(".items[0].id") + "/status";
        String kitchen = kitchen();
        setStatus(id, kitchen, "CONFIRMED");
        setStatus(id, kitchen, "PREPARING");

        assertThat(patch(first, waiter(), "{\"status\":\"READY\"}").status()).isEqualTo(403);
        Result ready = patch(first, kitchen, "{\"status\":\"READY\"}");
        assertThat(ready.<String>get(".status")).isEqualTo("PREPARING");
        assertThat(tableStatus(table)).isEqualTo("FOOD_READY");
        assertThat(patch(first, waiter(), "{\"status\":\"SERVED\"}").status()).isEqualTo(200);
        assertThat(tableStatus(table)).isEqualTo("FOOD_PREPARING");
    }

    @Test
    void serviceRequestIsNotDuplicated() {
        TestTable table = newTable();
        String json = "{\"sessionToken\":\"%s\",\"type\":\"CALL_WAITER\"}".formatted(openSession(table));

        long id = post("/api/guest/service-requests", null, json).id(".id");
        assertThat(post("/api/guest/service-requests", null, json).id(".id")).isEqualTo(id);

        assertThat(patch("/api/service-requests/" + id + "/complete", waiter(), null).status()).isEqualTo(200);
        assertThat(post("/api/guest/service-requests", null, json).id(".id")).isNotEqualTo(id);
    }

    @Test
    void emptySessionCanBeClosedButUnpaidOneCannot() {
        TestTable table = newTable();
        String url = "/api/tables/" + table.id() + "/close-session";
        String session = openSession(table);
        guestOrder(session, newFood("Món chưa trả tiền", 10_000), 1);
        assertThat(post(url, waiter(), null).status()).isEqualTo(409);

        long orderId = get("/api/guest/sessions/" + session, null).id(".orders[0].id");
        setStatus(orderId, waiter(), "CANCELLED");
        assertThat(post(url, waiter(), null).status()).isEqualTo(200);
        assertThat(tableStatus(table)).isEqualTo("AVAILABLE");
    }

    @Test
    void reportsMatchPayments() {
        String today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString();
        String range = "?from=" + today + "&to=" + today;
        long before = get("/api/admin/reports/summary" + range, admin()).id(".revenue");

        TestTable table = newTable();
        long food = newFood("Món bán rất chạy", 7_000);
        serve(guestOrder(openSession(table), food, 99).id(".id"));
        long payment = post("/api/payments", waiter(), "{\"tableId\":%d,\"method\":\"CASH\"}".formatted(table.id()))
                .id(".id");
        post("/api/payments/" + payment + "/confirm", waiter(), null);

        assertThat(get("/api/admin/reports/summary" + range, admin()).id(".revenue")).isEqualTo(before + 693_000);
        Result top = get("/api/admin/reports/top-foods" + range, admin());
        assertThat(top.id("[0].foodId")).isEqualTo(food);
        assertThat(top.id("[0].quantity")).isEqualTo(99);
        Result revenue = get("/api/admin/reports/revenue" + range, admin());
        assertThat(revenue.<String>get("[0].date")).isEqualTo(today);
        assertThat(revenue.id("[0].revenue")).isEqualTo(before + 693_000);
    }
}
