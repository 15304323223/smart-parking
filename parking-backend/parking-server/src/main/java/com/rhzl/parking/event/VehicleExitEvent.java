package com.rhzl.parking.event;

import java.time.LocalDateTime;

/**
 * 车辆出场事件
 */
public record VehicleExitEvent(String plateNo, String lotName, LocalDateTime exitTime) {
}
