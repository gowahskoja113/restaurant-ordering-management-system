package com.roms.backend.notification.config;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.auth.security.TokenAuthenticator;
import com.roms.backend.notification.service.Topics;
import com.roms.backend.user.entity.RoleName;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/** Nhân viên phải gửi JWT khi CONNECT; khách kết nối ẩn danh và chỉ nghe được topic lượt của mình. */
@Component
@RequiredArgsConstructor
public class StompSecurityInterceptor implements ChannelInterceptor {

    /**
     * Phải khớp đúng một UUID: broker so khớp destination theo pattern, nên nếu cho qua "/topic/**"
     * thì khách sẽ nghe được mọi bàn.
     */
    private static final Pattern SESSION_TOPIC =
            Pattern.compile(Pattern.quote(Topics.SESSION_PREFIX) + "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");

    private final TokenAuthenticator tokenAuthenticator;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
            String header = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
            if (header != null) {
                accessor.setUser(tokenAuthenticator.authenticate(header)
                        .orElseThrow(() -> new MessageDeliveryException(message, "Invalid token")));
            }
        } else if (command == StompCommand.SUBSCRIBE && !canSubscribe(accessor)) {
            throw new MessageDeliveryException(message, "Subscription denied");
        } else if (command == StompCommand.SEND) {
            // Client chỉ nhận; nếu cho SEND thì ai cũng phát được thông báo giả vào /topic
            throw new MessageDeliveryException(message, "Sending is not allowed");
        }
        return message;
    }

    private boolean canSubscribe(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            return false;
        }
        return switch (destination) {
            case Topics.KITCHEN -> hasAnyRole(accessor, RoleName.KITCHEN, RoleName.ADMIN);
            case Topics.WAITER -> hasAnyRole(accessor, RoleName.WAITER, RoleName.ADMIN);
            default -> SESSION_TOPIC.matcher(destination).matches();
        };
    }

    private boolean hasAnyRole(StompHeaderAccessor accessor, RoleName... roles) {
        return accessor.getUser() instanceof Authentication authentication
                && authentication.getPrincipal() instanceof StaffPrincipal principal
                && principal.hasAnyRole(roles);
    }
}
