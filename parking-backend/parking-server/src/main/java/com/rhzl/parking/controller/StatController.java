package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.OverviewDTO;
import com.rhzl.parking.api.dto.ScreenStatDTO;
import com.rhzl.parking.api.dto.WeatherDTO;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.service.ScreenService;
import com.rhzl.parking.service.StatService;
import com.rhzl.parking.service.WeatherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "06-运营统计")
@RestController
@RequestMapping("/api/stat")
@RequiredArgsConstructor
public class StatController {

    private final StatService statService;
    private final ScreenService screenService;
    private final WeatherService weatherService;

    @Operation(summary = "今日运营概览")
    @GetMapping("/overview")
    public R<OverviewDTO> overview() {
        return R.ok(statService.overview());
    }

    @Operation(summary = "大屏实时数据（WebSocket 断线时轮询兜底，无需登录）")
    @GetMapping("/screen")
    public R<ScreenStatDTO> screen() {
        return R.ok(screenService.snapshot());
    }

    @Operation(summary = "大屏天气（当前实况，免登录，10 分钟刷新一次）")
    @GetMapping("/weather")
    public R<WeatherDTO> weather() {
        return R.ok(weatherService.current());
    }
}
