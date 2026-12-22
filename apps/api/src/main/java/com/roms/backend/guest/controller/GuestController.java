package com.roms.backend.guest.controller;

import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.guest.dto.GuestPaymentRequest;
import com.roms.backend.guest.dto.GuestSessionResponse;
import com.roms.backend.guest.dto.GuestTableResponse;
import com.roms.backend.guest.dto.PaymentResultResponse;
import com.roms.backend.guest.service.GuestService;
import com.roms.backend.order.dto.GuestOrderRequest;
import com.roms.backend.order.dto.OrderResponse;
import com.roms.backend.order.service.OrderService;
import com.roms.backend.payment.dto.PaymentResponse;
import com.roms.backend.payment.service.PaymentService;
import com.roms.backend.servicerequest.dto.GuestServiceRequest;
import com.roms.backend.servicerequest.dto.ServiceRequestResponse;
import com.roms.backend.servicerequest.service.ServiceRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Guest", description = "API cho khách, không cần đăng nhập")
@SecurityRequirements
@RestController
@RequestMapping("/api/guest")
@RequiredArgsConstructor
public class GuestController {

    private final GuestService guestService;
    private final OrderService orderService;
    private final ServiceRequestService requestService;
    private final PaymentService paymentService;

    @Operation(summary = "Thông tin bàn từ mã QR", description = "Chỉ xem, chưa mở lượt")
    @GetMapping("/tables/{qrToken}")
    ApiResponse<GuestTableResponse> getTable(@PathVariable String qrToken) {
        return ApiResponse.ok(guestService.getTable(qrToken));
    }

    @Operation(summary = "Vào bàn", description = "Trả về lượt đang mở của bàn, hoặc mở lượt mới nếu bàn trống")
    @PostMapping("/tables/{qrToken}/session")
    ApiResponse<GuestSessionResponse> openSession(@PathVariable String qrToken) {
        return ApiResponse.ok(guestService.openSession(qrToken));
    }

    @Operation(summary = "Order, tạm tính và yêu cầu của lượt hiện tại")
    @GetMapping("/sessions/{sessionToken}")
    ApiResponse<GuestSessionResponse> getSession(@PathVariable String sessionToken) {
        return ApiResponse.ok(guestService.getSession(sessionToken));
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<OrderResponse> createOrder(@Valid @RequestBody GuestOrderRequest request) {
        return ApiResponse.ok(orderService.createGuestOrder(request));
    }

    @PostMapping("/service-requests")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<ServiceRequestResponse> createServiceRequest(@Valid @RequestBody GuestServiceRequest request) {
        return ApiResponse.ok(requestService.create(request));
    }

    @Operation(summary = "Tạo thanh toán online qua PayOS")
    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<PaymentResponse> createPayment(@Valid @RequestBody GuestPaymentRequest request) {
        return ApiResponse.ok(paymentService.createByGuest(request.sessionToken()));
    }

    @Operation(summary = "Kiểm tra kết quả sau khi quay về từ PayOS",
            description = "orderCode lấy từ URL trả về; kết quả luôn được hỏi lại từ PayOS")
    @PostMapping("/payments/{orderCode}/sync")
    ApiResponse<PaymentResultResponse> syncPayment(@PathVariable Long orderCode) {
        return ApiResponse.ok(new PaymentResultResponse(paymentService.syncByProviderCode(orderCode).status()));
    }
}
