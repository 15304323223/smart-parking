package com.rhzl.parking.event;

import java.time.LocalDateTime;

/**
 * 车辆入场事件
 * 单体项目用 Spring Event 解耦；接入 RabbitMQ 时只需替换发布者，业务代码不动。
 */
public record VehicleEntryEvent(String plateNo, String lotName, String spaceNo, LocalDateTime entryTime) {
}
