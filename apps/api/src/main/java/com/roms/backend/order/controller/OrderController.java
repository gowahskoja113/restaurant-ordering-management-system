package com.roms.backend.order.controller;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.order.dto.OrderFilter;
import com.roms.backend.order.dto.OrderItemStatusRequest;
import com.roms.backend.order.dto.OrderResponse;
import com.roms.backend.order.dto.OrderStatusRequest;
import com.roms.backend.order.dto.StaffOrderRequest;
import com.roms.backend.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Orders")
@RestController
@RequestMapping("/api/orders")
@PreAuthorize("hasAnyRole('ADMIN', 'WAITER', 'KITCHEN')")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "Tìm order", description = "Waiter và bếp chỉ thấy order hôm nay hoặc của khách đang ngồi")
    @GetMapping
    ApiResponse<PageResponse<OrderResponse>> search(@ParameterObject OrderFilter filter,
                                                    @RequestParam(defaultValue = "true") boolean newestFirst,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(orderService.search(filter, newestFirst, page, size, principal));
    }

    @GetMapping("/{id}")
    ApiResponse<OrderResponse> get(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(orderService.getById(id, principal));
    }

    @Operation(summary = "Waiter đặt món giúp khách")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<OrderResponse> create(@Valid @RequestBody StaffOrderRequest request,
                                      @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(orderService.createStaffOrder(request, principal.id()));
    }

    @Operation(summary = "Chuyển trạng thái order",
            description = "CONFIRMED, PREPARING, READY: bếp. SERVED: waiter. CANCELLED: khi còn PENDING/CONFIRMED.")
    @PatchMapping("/{id}/status")
    ApiResponse<OrderResponse> changeStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest request,
                                            @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(orderService.changeStatus(id, request, principal));
    }

    @Operation(summary = "Chuyển trạng thái từng món", description = "READY: bếp. SERVED: waiter.")
    @PatchMapping("/{id}/items/{itemId}/status")
    ApiResponse<OrderResponse> changeItemStatus(@PathVariable Long id, @PathVariable Long itemId,
                                                @Valid @RequestBody OrderItemStatusRequest request,
                                                @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(orderService.changeItemStatus(id, itemId, request, principal));
    }
}
