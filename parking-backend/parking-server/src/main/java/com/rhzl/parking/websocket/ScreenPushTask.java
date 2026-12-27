package com.rhzl.parking.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时推送：即使没有出入场事件，大屏也能保持数据新鲜（在线人数、收入等）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScreenPushTask {

    private final ParkingScreenWebSocketHandler handler;

    @Scheduled(fixedRateString = "${parking.screen.push-interval-ms:3000}")
    public void push() {
        if (handler.onlineCount() > 0) {
            handler.broadcastAll();
        }
    }
}
