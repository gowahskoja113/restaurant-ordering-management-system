package com.roms.backend.payment.repository;

import com.roms.backend.payment.entity.Payment;
import com.roms.backend.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {

    interface PaidAmount {
        Instant getPaidAt();

        BigDecimal getAmount();
    }

    Optional<Payment> findBySessionIdAndStatus(Long sessionId, PaymentStatus status);

    Optional<Payment> findByProviderOrderCode(Long providerOrderCode);

    @Query("select p.session.table.id from Payment p where p.id = :id")
    Optional<Long> findTableIdByPaymentId(Long id);

    @Query("""
            select p.paidAt as paidAt, p.amount as amount from Payment p
            where p.status = com.roms.backend.payment.entity.PaymentStatus.PAID
              and p.paidAt >= :from and p.paidAt < :to
            """)
    List<PaidAmount> findPaidBetween(Instant from, Instant to);
}
