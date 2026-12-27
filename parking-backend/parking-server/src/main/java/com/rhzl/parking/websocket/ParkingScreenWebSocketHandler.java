package com.rhzl.parking.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rhzl.parking.api.dto.ScreenStatDTO;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.service.ScreenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 余位大屏 WebSocket（多租户）：每个连接绑定一个租户，只推自己租户的数据。
 * <p>
 * 连接地址：ws://host/ws/parking?tenantId=2
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ParkingScreenWebSocketHandler extends TextWebSocketHandler {

    /** session -> tenantId */
    private static final Map<WebSocketSession, Long> SESSIONS = new ConcurrentHashMap<>();

    private final ScreenService screenService;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long tenantId = resolveTenant(session);
        SESSIONS.put(session, tenantId);
        log.info("大屏连接建立: 租户={}, session={}, 当前在线 {}", tenantId, session.getId(), SESSIONS.size());
        // 连接即推一次全量，避免大屏首屏空白
        ScreenStatDTO data = TenantContext.executeAs(tenantId, screenService::snapshot);
        send(session, data, tenantId);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        SESSIONS.remove(session);
        log.info("大屏连接关闭: {}, 当前在线 {}", session.getId(), SESSIONS.size());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        SESSIONS.remove(session);
        log.warn("大屏连接异常: {}", exception.getMessage());
    }

    /**
     * 只推给当前租户（出入场事件用，事件发生在哪个租户就推哪个租户）
     */
    public void broadcast() {
        broadcast(TenantContext.currentOrDefault());
    }

    /**
     * 推给所有租户（定时任务用，保证每个租户的大屏都新鲜）
     */
    public void broadcastAll() {
        Set<Long> tenants = new LinkedHashSet<>(SESSIONS.values());
        for (Long tenantId : tenants) {
            broadcast(tenantId);
        }
    }

    public void broadcast(Long tenantId) {
        List<WebSocketSession> targets = new ArrayList<>();
        SESSIONS.forEach((session, id) -> {
            if (id.equals(tenantId)) {
                targets.add(session);
            }
        });
        if (targets.isEmpty()) {
            return;
        }
        ScreenStatDTO data = TenantContext.executeAs(tenantId, screenService::snapshot);
        for (WebSocketSession session : targets) {
            try {
                send(session, data, tenantId);
            } catch (Exception e) {
                log.warn("推送大屏数据失败: {}", e.getMessage());
                SESSIONS.remove(session);
            }
        }
    }

    public int onlineCount() {
        return SESSIONS.size();
    }

    public int onlineCount(Long tenantId) {
        return (int) SESSIONS.values().stream().filter(tenantId::equals).count();
    }

    private Long resolveTenant(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null || uri.getQuery() == null) {
            return TenantContext.DEFAULT_TENANT_ID;
        }
        for (String pair : uri.getQuery().split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0 && "tenantId".equals(pair.substring(0, idx))) {
                try {
                    long id = Long.parseLong(pair.substring(idx + 1));
                    if (id > 0) {
                        return id;
                    }
                } catch (NumberFormatException ignored) {
                    // 参数非法时走默认租户
                }
            }
        }
        return TenantContext.DEFAULT_TENANT_ID;
    }

    private void send(WebSocketSession session, ScreenStatDTO data, Long tenantId) throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
                "type", "screen",
                "tenantId", tenantId,
                "data", data
        ));
        synchronized (session) {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(payload));
            }
        }
    }
}
