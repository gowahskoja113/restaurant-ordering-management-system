package com.roms.backend.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** @param date ngày, hoặc ngày đầu tháng khi nhóm theo tháng */
public record RevenuePoint(LocalDate date, BigDecimal revenue) {
}
