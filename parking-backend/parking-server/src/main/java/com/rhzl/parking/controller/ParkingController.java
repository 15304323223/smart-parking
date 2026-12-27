package com.rhzl.parking.controller;

import com.rhzl.parking.api.dto.EntryCommand;
import com.rhzl.parking.api.dto.EntryResult;
import com.rhzl.parking.api.dto.ExitCommand;
import com.rhzl.parking.api.dto.ExitResult;
import com.rhzl.parking.api.service.ParkingGatewayService;
import com.rhzl.parking.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台手工入场 / 出场（无硬件时的演示入口，真实设备走 /api/device/**）
 */
@Tag(name = "07-手工出入场")
@RestController
@RequestMapping("/api/parking")
@RequiredArgsConstructor
public class ParkingController {

    private final ParkingGatewayService parkingGatewayService;

    @Operation(summary = "手工入场")
    @PostMapping("/entry")
    public R<EntryResult> entry(@Valid @RequestBody EntryCommand command) {
        command.setSource(2);
        EntryResult result = parkingGatewayService.entry(command);
        return result.isSuccess() ? R.ok(result) : R.fail(result.getMessage());
    }

    @Operation(summary = "手工出场（生成账单）")
    @PostMapping("/exit")
    public R<ExitResult> exit(@Valid @RequestBody ExitCommand command) {
        command.setSource(2);
        ExitResult result = parkingGatewayService.exit(command);
        return result.isSuccess() ? R.ok(result) : R.fail(result.getMessage());
    }
}
