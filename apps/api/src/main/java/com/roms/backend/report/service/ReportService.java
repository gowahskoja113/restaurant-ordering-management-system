package com.roms.backend.report.service;

import com.roms.backend.common.config.AppProperties;
import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.order.repository.OrderRepository;
import com.roms.backend.payment.repository.PaymentRepository;
import com.roms.backend.payment.repository.PaymentRepository.PaidAmount;
import com.roms.backend.report.dto.GroupBy;
import com.roms.backend.report.dto.RevenuePoint;
import com.roms.backend.report.dto.SummaryResponse;
import com.roms.backend.report.dto.TopFoodResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Ngày được tính theo múi giờ của quán (app.timezone), không phải UTC. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private static final int MAX_YEARS = 2;

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final AppProperties properties;

    public SummaryResponse getSummary(LocalDate from, LocalDate to) {
        validate(from, to);
        List<PaidAmount> payments = paymentRepository.findPaidBetween(startOf(from), endOf(to));
        return new SummaryResponse(
                payments.stream().map(PaidAmount::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                payments.size(),
                orderRepository.countCreatedBetween(startOf(from), endOf(to)),
                orderRepository.countCreatedBetween(startOf(from), endOf(to), OrderStatus.CANCELLED));
    }

    public List<TopFoodResponse> getTopFoods(LocalDate from, LocalDate to, int limit) {
        validate(from, to);
        return orderRepository.findTopFoods(startOf(from), endOf(to), Limit.of(Math.clamp(limit, 1, 50)));
    }

    /** Ngày/tháng không có doanh thu vẫn có mặt với giá trị 0, để biểu đồ không bị đứt. */
    public List<RevenuePoint> getRevenue(LocalDate from, LocalDate to, GroupBy groupBy) {
        validate(from, to);
        Map<LocalDate, BigDecimal> buckets = new TreeMap<>();
        for (LocalDate date = bucket(from, groupBy); !date.isAfter(to);
             date = groupBy == GroupBy.MONTH ? date.plusMonths(1) : date.plusDays(1)) {
            buckets.put(date, BigDecimal.ZERO);
        }
        for (PaidAmount payment : paymentRepository.findPaidBetween(startOf(from), endOf(to))) {
            LocalDate date = payment.getPaidAt().atZone(properties.timezone()).toLocalDate();
            buckets.merge(bucket(date, groupBy), payment.getAmount(), BigDecimal::add);
        }
        return buckets.entrySet().stream().map(e -> new RevenuePoint(e.getKey(), e.getValue())).toList();
    }

    private static LocalDate bucket(LocalDate date, GroupBy groupBy) {
        return groupBy == GroupBy.MONTH ? date.withDayOfMonth(1) : date;
    }

    private static void validate(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw BusinessException.badRequest("Ngày bắt đầu phải trước ngày kết thúc");
        }
        if (from.plusYears(MAX_YEARS).isBefore(to)) {
            throw BusinessException.badRequest("Khoảng thời gian tối đa " + MAX_YEARS + " năm");
        }
    }

    private Instant startOf(LocalDate date) {
        return date.atStartOfDay(properties.timezone()).toInstant();
    }

    private Instant endOf(LocalDate date) {
        return startOf(date.plusDays(1));
    }
}
