package com.roms.backend.report.dto;

import java.math.BigDecimal;

public record TopFoodResponse(Long foodId, String foodName, Long quantity, BigDecimal revenue) {
}
