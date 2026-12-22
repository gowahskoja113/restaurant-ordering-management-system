package com.roms.backend.order.repository;

import com.roms.backend.order.entity.Order;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.report.dto.TopFoodResponse;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    @Query(value = "SELECT NEXT VALUE FOR order_code_seq", nativeQuery = true)
    Long nextOrderCode();

    Optional<Order> findByClientRequestId(String clientRequestId);

    List<Order> findBySessionIdOrderById(Long sessionId);

    boolean existsBySessionIdAndStatusNot(Long sessionId, OrderStatus status);

    @Query("select o.session.table.id from Order o where o.id = :orderId")
    Optional<Long> findTableIdByOrderId(Long orderId);

    @Query("select distinct o.status from Order o where o.session.id = :sessionId")
    Set<OrderStatus> findStatusesBySessionId(Long sessionId);

    @Query("""
            select count(i) > 0 from OrderItem i
            where i.order.session.id = :sessionId
              and i.status = com.roms.backend.order.entity.OrderItemStatus.READY
            """)
    boolean existsReadyItem(Long sessionId);

    @Query("select count(o) from Order o where o.createdAt >= :from and o.createdAt < :to")
    long countCreatedBetween(Instant from, Instant to);

    @Query("select count(o) from Order o where o.createdAt >= :from and o.createdAt < :to and o.status = :status")
    long countCreatedBetween(Instant from, Instant to, OrderStatus status);

    /** Tính theo ngày thanh toán để khớp với số liệu doanh thu. */
    @Query("""
            select new com.roms.backend.report.dto.TopFoodResponse(
                f.id, f.name, sum(i.quantity), sum(i.unitPrice * i.quantity))
            from OrderItem i
            join i.food f
            join i.order o
            join Payment p on p.session = o.session
            where o.status = com.roms.backend.order.entity.OrderStatus.COMPLETED
              and p.status = com.roms.backend.payment.entity.PaymentStatus.PAID
              and p.paidAt >= :from and p.paidAt < :to
            group by f.id, f.name
            order by sum(i.quantity) desc, f.id
            """)
    List<TopFoodResponse> findTopFoods(Instant from, Instant to, Limit limit);
}
