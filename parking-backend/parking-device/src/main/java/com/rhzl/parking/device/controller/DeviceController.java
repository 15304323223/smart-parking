package com.rhzl.parking.device.controller;

import com.rhzl.parking.api.dto.EntryCommand;
import com.rhzl.parking.api.dto.EntryResult;
import com.rhzl.parking.api.dto.ExitCommand;
import com.rhzl.parking.api.dto.ExitResult;
import com.rhzl.parking.api.service.ParkingGatewayService;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.device.dto.DeviceReportRequest;
import com.rhzl.parking.device.entity.Device;
import com.rhzl.parking.device.entity.GateRecord;
import com.rhzl.parking.device.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 设备接入：模拟相机识别上报、道闸开关。
 * 真实设备通过 MQTT / HTTP 回调进来，最终都调用这里同一套业务。
 */
@Tag(name = "09-设备接入")
@RestController
@RequestMapping("/api/device")
@RequiredArgsConstructor
public class DeviceController {

    private final ParkingGatewayService parkingGatewayService;
    private final DeviceService deviceService;

    @Operation(summary = "入口相机上报 -> 入场并抬杆")
    @PostMapping("/entry/report")
    public R<EntryResult> entryReport(@Valid @RequestBody DeviceReportRequest request) {
        EntryCommand command = new EntryCommand();
        command.setLotCode(request.getLotCode());
        command.setPlateNo(request.getPlateNo());
        command.setDeviceCode(request.getDeviceCode());
        command.setSource(1);
        EntryResult result = parkingGatewayService.entry(command);
        deviceService.record(request.getDeviceCode(), parkingGatewayService.resolveLotId(request.getLotCode()),
                request.getPlateNo(), 1, 1, result.isSuccess(), result.getMessage());
        return result.isSuccess() ? R.ok(result) : R.fail(result.getMessage());
    }

    @Operation(summary = "出口相机上报 -> 计费，需支付则不开闸")
    @PostMapping("/exit/report")
    public R<ExitResult> exitReport(@Valid @RequestBody DeviceReportRequest request) {
        ExitCommand command = new ExitCommand();
        command.setLotCode(request.getLotCode());
        command.setPlateNo(request.getPlateNo());
        command.setDeviceCode(request.getDeviceCode());
        command.setSource(1);
        ExitResult result = parkingGatewayService.exit(command);
        deviceService.record(request.getDeviceCode(), parkingGatewayService.resolveLotId(request.getLotCode()),
                request.getPlateNo(), 2, 1, result.isSuccess() && result.isOpenGate(), result.getMessage());
        return result.isSuccess() ? R.ok(result) : R.fail(result.getMessage());
    }

    @Operation(summary = "设备列表")
    @GetMapping("/list")
    public R<List<Device>> list() {
        return R.ok(deviceService.listDevices());
    }

    @Operation(summary = "最近开关闸记录")
    @GetMapping("/gate-records")
    public R<List<GateRecord>> gateRecords(@RequestParam(defaultValue = "20") int limit) {
        return R.ok(deviceService.recentRecords(limit));
    }

    @Operation(summary = "心跳（设备保活）")
    @PostMapping("/heartbeat")
    public R<Void> heartbeat(@RequestParam String deviceCode) {
        return deviceService.touch(deviceCode) ? R.ok() : R.fail("设备不存在");
    }
}
