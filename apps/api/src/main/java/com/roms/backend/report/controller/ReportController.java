package com.roms.backend.report.controller;

import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.report.dto.GroupBy;
import com.roms.backend.report.dto.RevenuePoint;
import com.roms.backend.report.dto.SummaryResponse;
import com.roms.backend.report.dto.TopFoodResponse;
import com.roms.backend.report.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Reports")
@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/summary")
    ApiResponse<SummaryResponse> getSummary(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return ApiResponse.ok(reportService.getSummary(from, to));
    }

    @GetMapping("/top-foods")
    ApiResponse<List<TopFoodResponse>> getTopFoods(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                                   @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.ok(reportService.getTopFoods(from, to, limit));
    }

    @GetMapping("/revenue")
    ApiResponse<List<RevenuePoint>> getRevenue(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                               @RequestParam(defaultValue = "DAY") GroupBy groupBy) {
        return ApiResponse.ok(reportService.getRevenue(from, to, groupBy));
    }
}
