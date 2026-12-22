package com.roms.backend.order;

import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.order.entity.Order;
import com.roms.backend.order.entity.OrderItem;
import com.roms.backend.order.entity.OrderItemStatus;
import com.roms.backend.order.entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderTest {

    private Order order;

    @BeforeEach
    void setUp() {
        order = Order.builder().orderCode(1001L).build();
        order.addItem(item(1L, 50_000, 2));
        order.addItem(item(2L, 30_000, 1));
    }

    @Test
    void totalIsSumOfLines() {
        assertThat(order.getTotalAmount()).isEqualByComparingTo("130000");
    }

    @Test
    void orderBecomesReadyOnlyWhenEveryItemIsReady() {
        startPreparing();

        order.markItemReady(1L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);

        order.markItemReady(2L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
    }

    @Test
    void itemServedEarlyIsNotResetWhenOrderBecomesReady() {
        startPreparing();
        order.markItemReady(1L);
        order.markItemServed(1L);
        order.markItemReady(2L);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        assertThat(order.getItems().getFirst().getStatus()).isEqualTo(OrderItemStatus.SERVED);

        order.markItemServed(2L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SERVED);
    }

    @Test
    void movingWholeOrderMovesItems() {
        startPreparing();
        order.transitionTo(OrderStatus.READY);
        order.transitionTo(OrderStatus.SERVED);

        assertThat(order.getItems()).allMatch(item -> item.getStatus() == OrderItemStatus.SERVED);
    }

    @Test
    void cannotMarkItemReadyBeforePreparing() {
        assertThatThrownBy(() -> order.markItemReady(1L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void cannotCancelOnceKitchenStarted() {
        startPreparing();
        assertThatThrownBy(() -> order.transitionTo(OrderStatus.CANCELLED)).isInstanceOf(BusinessException.class);
    }

    private void startPreparing() {
        order.transitionTo(OrderStatus.CONFIRMED);
        order.transitionTo(OrderStatus.PREPARING);
    }

    private static OrderItem item(Long id, long price, int quantity) {
        OrderItem item = OrderItem.builder().foodName("Món " + id).unitPrice(BigDecimal.valueOf(price))
                .quantity(quantity).build();
        item.setId(id);
        return item;
    }
}
