package com.roms.backend.servicerequest.controller;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.servicerequest.dto.ServiceRequestResponse;
import com.roms.backend.servicerequest.entity.RequestStatus;
import com.roms.backend.servicerequest.service.ServiceRequestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Service requests")
@RestController
@RequestMapping("/api/service-requests")
@PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
@RequiredArgsConstructor
public class ServiceRequestController {

    private final ServiceRequestService requestService;

    @GetMapping
    ApiResponse<PageResponse<ServiceRequestResponse>> search(
            @RequestParam(defaultValue = "PENDING") RequestStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ApiResponse.ok(requestService.search(status, page, size));
    }

    @PatchMapping("/{id}/complete")
    ApiResponse<ServiceRequestResponse> complete(@PathVariable Long id,
                                                 @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(requestService.complete(id, principal.id()));
    }
}
