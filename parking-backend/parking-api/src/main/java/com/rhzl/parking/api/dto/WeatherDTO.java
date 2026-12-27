package com.rhzl.parking.api.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 大屏天气（当前实况 + 今日温度区间）
 */
@Data
public class WeatherDTO {

    /** 城市名 */
    private String city;
    /** 天气文字，如「晴」「多云」 */
    private String text;
    /** 天气图标（emoji，前端直接展示） */
    private String icon;
    /** 当前温度 ℃ */
    private Double temperature;
    /** 体感温度 ℃ */
    private Double apparentTemperature;
    /** 今日最高 ℃ */
    private Double tempMax;
    /** 今日最低 ℃ */
    private Double tempMin;
    /** 相对湿度 % */
    private Integer humidity;
    /** 风速 km/h */
    private Double windSpeed;
    /** WMO 天气码 */
    private Integer weatherCode;
    /** 数据更新时间 */
    private LocalDateTime updateTime;
    /** 数据来源 */
    private String source;
}
