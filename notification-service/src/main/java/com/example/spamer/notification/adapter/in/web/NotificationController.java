package com.example.spamer.notification.adapter.in.web;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.notification.adapter.in.web.dto.NotificationResponse;
import com.example.spamer.notification.adapter.in.web.dto.UnreadCountResponse;
import com.example.spamer.notification.application.port.in.QueryNotificationsUseCase;
import com.example.spamer.notification.application.port.in.QueryNotificationsUseCase.NotificationQuery;
import com.example.spamer.notification.domain.Notification;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@Validated
@RequiredArgsConstructor
public class NotificationController {

    private final QueryNotificationsUseCase notifications;

    /** Свои уведомления, новые первыми. Супервайзер может указать {@code userId} или смотреть все. */
    @GetMapping
    public ResponseEntity<List<NotificationResponse>> list(
            @RequestParam(required = false) UUID userId,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        CurrentUser actor = CurrentUser.from(jwt);
        NotificationQuery query = new NotificationQuery(userId, unreadOnly, page, size);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(notifications.count(query, actor)))
                .body(notifications.list(query, actor).stream().map(NotificationController::toResponse).toList());
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return new UnreadCountResponse(notifications.unreadCount(CurrentUser.from(jwt)));
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(
            @PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return toResponse(notifications.markRead(id, CurrentUser.from(jwt)));
    }

    static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.id(), n.userId(), n.type(), n.title(), n.message(),
                n.source(), n.createdAt(), n.readAt(), n.isRead());
    }
}
