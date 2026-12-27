package com.rhzl.parking.event;

import com.rhzl.parking.websocket.ParkingScreenWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 停车事件监听：出入场后立即刷新大屏，并输出通知日志。
 * 真实项目这里可以替换为 RabbitMQ 消费者 / 消息表 + 定时补偿。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ParkingEventListener {

    private final ParkingScreenWebSocketHandler screenHandler;

    @EventListener
    public void onEntry(VehicleEntryEvent event) {
        log.info("入场通知 -> 车牌: {}, 车场: {}, 车位: {}, 时间: {}",
                event.plateNo(), event.lotName(), event.spaceNo(), event.entryTime());
        screenHandler.broadcast();
    }

    @EventListener
    public void onExit(VehicleExitEvent event) {
        log.info("出场通知 -> 车牌: {}, 车场: {}, 时间: {}",
                event.plateNo(), event.lotName(), event.exitTime());
        screenHandler.broadcast();
    }
}
