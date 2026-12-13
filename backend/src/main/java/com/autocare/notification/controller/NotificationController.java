package com.autocare.notification.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.notification.dto.NotificationResponse;
import com.autocare.notification.service.NotificationService;
import com.autocare.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications/me")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> listMyNotifications(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        List<NotificationResponse> items = notificationService.listForUser(currentUser.getUserId());
        long unreadCount = items.stream().filter(n -> !n.read()).count();
        return ApiResponse.ok(Map.of(
                "items", items,
                "unreadCount", unreadCount
        ));
    }

    @PatchMapping("/{notificationId}/read")
    public ApiResponse<NotificationResponse> markRead(
            @PathVariable String notificationId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Notification marked as read",
                notificationService.markRead(notificationId, currentUser.getUserId())
        );
    }

    @PatchMapping("/read-all")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        notificationService.markAllRead(currentUser.getUserId());
        return ApiResponse.ok("All notifications marked as read", null);
    }
}
