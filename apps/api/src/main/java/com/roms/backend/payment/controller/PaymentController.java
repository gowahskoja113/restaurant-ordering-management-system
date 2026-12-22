package com.roms.backend.payment.controller;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.payment.dto.BillResponse;
import com.roms.backend.payment.dto.CreatePaymentRequest;
import com.roms.backend.payment.dto.PaymentResponse;
import com.roms.backend.payment.entity.PaymentMethod;
import com.roms.backend.payment.entity.PaymentStatus;
import com.roms.backend.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@Tag(name = "Payments")
@RestController
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/api/tables/{tableId}/bill")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<BillResponse> getBill(@PathVariable Long tableId) {
        return ApiResponse.ok(paymentService.getBill(tableId));
    }

    @GetMapping("/api/payments")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<PageResponse<PaymentResponse>> search(@RequestParam(required = false) PaymentStatus status,
                                                      @RequestParam(required = false) PaymentMethod method,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(paymentService.search(status, method, page, size));
    }

    @GetMapping("/api/payments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<PaymentResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(paymentService.getById(id));
    }

    @PostMapping("/api/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request) {
        return ApiResponse.ok(paymentService.createByStaff(request));
    }

    @Operation(summary = "Xác nhận đã thu tiền mặt")
    @PostMapping("/api/payments/{id}/confirm")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<PaymentResponse> confirm(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(paymentService.confirmCash(id, principal.id()));
    }

    @PostMapping("/api/payments/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<PaymentResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok(paymentService.cancel(id));
    }

    @Operation(summary = "Kiểm tra lại trạng thái với PayOS")
    @PostMapping("/api/payments/{id}/sync")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    ApiResponse<PaymentResponse> sync(@PathVariable Long id) {
        return ApiResponse.ok(paymentService.sync(id));
    }

    @Operation(summary = "PayOS gọi khi có giao dịch", description = "Xác thực bằng chữ ký HMAC trong body")
    @PostMapping("/api/payments/payos/webhook")
    ApiResponse<Void> payOsWebhook(@RequestBody JsonNode payload) {
        paymentService.handleWebhook(payload);
        return ApiResponse.ok(null);
    }
}
