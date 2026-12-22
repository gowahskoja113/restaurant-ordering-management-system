package com.roms.backend.order;

import com.roms.backend.order.entity.OrderStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Map;
import java.util.Set;

import static com.roms.backend.order.entity.OrderStatus.CANCELLED;
import static com.roms.backend.order.entity.OrderStatus.COMPLETED;
import static com.roms.backend.order.entity.OrderStatus.CONFIRMED;
import static com.roms.backend.order.entity.OrderStatus.PENDING;
import static com.roms.backend.order.entity.OrderStatus.PREPARING;
import static com.roms.backend.order.entity.OrderStatus.READY;
import static com.roms.backend.order.entity.OrderStatus.SERVED;
import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusTest {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = Map.of(
            PENDING, Set.of(CONFIRMED, CANCELLED),
            CONFIRMED, Set.of(PREPARING, CANCELLED),
            PREPARING, Set.of(READY),
            READY, Set.of(SERVED),
            SERVED, Set.of(COMPLETED),
            COMPLETED, Set.of(),
            CANCELLED, Set.of());

    @ParameterizedTest
    @EnumSource
    void onlyAllowsDocumentedTransitions(OrderStatus from) {
        for (OrderStatus to : OrderStatus.values()) {
            assertThat(from.canTransitionTo(to)).as("%s -> %s", from, to).isEqualTo(ALLOWED.get(from).contains(to));
        }
    }
}
