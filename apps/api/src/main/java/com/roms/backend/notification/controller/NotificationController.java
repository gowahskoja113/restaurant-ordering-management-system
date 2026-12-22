package com.roms.backend.notification.controller;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.notification.dto.NotificationMessage;
import com.roms.backend.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Notifications")
@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** 30 thông báo gần nhất dành cho vai trò của người đang đăng nhập. */
    @GetMapping("/api/notifications")
    ApiResponse<List<NotificationMessage>> getRecent(@AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(notificationService.getRecent(principal));
    }
}
