package com.roms.backend.notification;

import com.roms.backend.support.IntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class WebSocketIT extends IntegrationTest {

    private static final long SUBSCRIBE_DELAY_MILLIS = 300;

    @LocalServerPort
    private int port;

    private final List<StompSession> sessions = new ArrayList<>();

    @AfterEach
    void disconnect() {
        sessions.stream().filter(StompSession::isConnected).forEach(StompSession::disconnect);
    }

    @Test
    void kitchenAndGuestReceiveEvents() throws Exception {
        TestTable table = newTable();
        long food = newFood("Món real-time", 10_000);
        String session = openSession(table);
        BlockingQueue<String> kitchen = subscribe(kitchen(), "/topic/kitchen");
        BlockingQueue<String> guest = subscribe(null, "/topic/sessions/" + session);

        long order = guestOrder(session, food, 1).id(".id");
        assertThat(kitchen.poll(5, TimeUnit.SECONDS)).contains("NEW_ORDER").doesNotContain(session);
        assertThat(guest.poll(5, TimeUnit.SECONDS)).contains("NEW_ORDER");

        setStatus(order, kitchen(), "CONFIRMED");
        assertThat(guest.poll(5, TimeUnit.SECONDS)).contains("ORDER_CONFIRMED");
    }

    @Test
    void anonymousCannotListenToStaffOrWildcardTopics() throws Exception {
        for (String topic : List.of("/topic/kitchen", "/topic/waiter", "/topic/**", "/topic/sessions/*")) {
            assertDenied(null, topic);
        }
        assertDenied(waiter(), "/topic/kitchen");
    }

    private void assertDenied(String token, String topic) throws Exception {
        subscribe(token, topic);
        StompSession session = sessions.getLast();
        for (int i = 0; i < 50 && session.isConnected(); i++) {
            Thread.sleep(50);
        }
        assertThat(session.isConnected()).as(topic).isFalse();
    }

    private BlockingQueue<String> subscribe(String token, String topic) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new StringMessageConverter(StandardCharsets.UTF_8) {
            @Override
            protected boolean supportsMimeType(org.springframework.messaging.MessageHeaders headers) {
                return true;
            }
        });
        StompHeaders headers = new StompHeaders();
        if (token != null) {
            headers.add("Authorization", "Bearer " + token);
        }
        StompSession session = client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(),
                headers, new StompSessionHandlerAdapter() {
                }).get(5, TimeUnit.SECONDS);
        sessions.add(session);
        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        session.subscribe(topic, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders frameHeaders) {
                return String.class;
            }

            @Override
            public void handleFrame(StompHeaders frameHeaders, Object payload) {
                messages.add((String) payload);
            }
        });
        // SUBSCRIBE không có phản hồi, chờ broker xử lý xong
        Thread.sleep(SUBSCRIBE_DELAY_MILLIS);
        return messages;
    }
}
