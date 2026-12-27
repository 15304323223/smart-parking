package com.rhzl.parking.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rhzl.parking.api.dto.WeatherDTO;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 大屏天气：定时拉取真实天气并缓存在内存，接口只读缓存，避免大屏轮询打爆第三方。
 * 数据源 Open-Meteo（免注册、免 Key）；生产可换成和风/高德/中国天气并保留同样的 DTO。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherService {

    /** 上海人民广场 */
    private static final double LAT = 31.2304;
    private static final double LNG = 121.4737;
    private static final String CITY = "上海";

    private static final String URL = "https://api.open-meteo.com/v1/forecast"
            + "?latitude=" + LAT + "&longitude=" + LNG
            + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m"
            + "&daily=temperature_2m_max,temperature_2m_min"
            + "&timezone=Asia%2FShanghai&forecast_days=1";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .build();

    /** 最近一次成功拉取的数据 */
    private volatile WeatherDTO cached;

    @PostConstruct
    public void init() {
        refresh();
    }

    /**
     * 每 10 分钟刷新一次（大屏取缓存，真实天气变化足够）
     */
    @Scheduled(initialDelay = 600_000, fixedDelayString = "${parking.weather.refresh-ms:600000}")
    public void refresh() {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
                    .timeout(Duration.ofSeconds(8))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                log.warn("天气接口返回异常状态: {}", response.statusCode());
                return;
            }
            cached = parse(response.body());
            log.info("天气刷新成功: {} {} {}℃", cached.getCity(), cached.getText(), cached.getTemperature());
        } catch (Exception e) {
            // 网络异常不抛出，继续使用上一次缓存
            log.warn("天气刷新失败，沿用上次数据: {}", e.getMessage());
        }
    }

    public WeatherDTO current() {
        if (cached == null) {
            refresh();
        }
        return cached;
    }

    private WeatherDTO parse(String body) throws Exception {
        JsonNode root = objectMapper.readTree(body);
        JsonNode current = root.path("current");
        JsonNode daily = root.path("daily");

        int code = current.path("weather_code").asInt(0);
        WeatherDTO dto = new WeatherDTO();
        dto.setCity(CITY);
        dto.setWeatherCode(code);
        dto.setText(text(code));
        dto.setIcon(icon(code));
        dto.setTemperature(round(current.path("temperature_2m").asDouble()));
        dto.setApparentTemperature(round(current.path("apparent_temperature").asDouble()));
        dto.setHumidity(current.path("relative_humidity_2m").asInt());
        dto.setWindSpeed(round(current.path("wind_speed_10m").asDouble()));
        dto.setTempMax(round(firstOf(daily.path("temperature_2m_max"))));
        dto.setTempMin(round(firstOf(daily.path("temperature_2m_min"))));
        dto.setUpdateTime(LocalDateTime.now());
        dto.setSource("Open-Meteo");
        return dto;
    }

    private double firstOf(JsonNode array) {
        return array.isArray() && !array.isEmpty() ? array.get(0).asDouble() : 0;
    }

    private Double round(double value) {
        return Math.round(value * 10) / 10.0;
    }

    /**
     * WMO 天气码 -> 中文
     */
    private String text(int code) {
        if (code == 0) return "晴";
        if (code == 1) return "晴间多云";
        if (code == 2) return "多云";
        if (code == 3) return "阴";
        if (code == 45 || code == 48) return "雾";
        if (code >= 51 && code <= 57) return "毛毛雨";
        if (code >= 61 && code <= 65) return "雨";
        if (code == 66 || code == 67) return "冻雨";
        if (code >= 71 && code <= 77) return "雪";
        if (code >= 80 && code <= 82) return "阵雨";
        if (code == 85 || code == 86) return "阵雪";
        if (code == 95) return "雷阵雨";
        if (code == 96 || code == 99) return "雷阵雨伴冰雹";
        return "未知";
    }

    /**
     * WMO 天气码 -> emoji
     */
    private String icon(int code) {
        if (code == 0 || code == 1) return "☀️";
        if (code == 2) return "⛅";
        if (code == 3) return "☁️";
        if (code == 45 || code == 48) return "🌫️";
        if (code >= 51 && code <= 57) return "🌦️";
        if (code >= 61 && code <= 67) return "🌧️";
        if (code >= 71 && code <= 77) return "❄️";
        if (code >= 80 && code <= 82) return "🌧️";
        if (code == 85 || code == 86) return "🌨️";
        if (code >= 95) return "⛈️";
        return "🌡️";
    }
}
