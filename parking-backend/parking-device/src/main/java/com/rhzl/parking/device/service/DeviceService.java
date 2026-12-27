package com.rhzl.parking.device.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.device.entity.Device;
import com.rhzl.parking.device.entity.GateRecord;
import com.rhzl.parking.device.mapper.DeviceMapper;
import com.rhzl.parking.device.mapper.GateRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备与开关闸流水
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final GateRecordMapper gateRecordMapper;

    public List<Device> listDevices() {
        return deviceMapper.selectList(Wrappers.<Device>lambdaQuery().orderByAsc(Device::getId));
    }

    public Device getByCode(String deviceCode) {
        if (deviceCode == null || deviceCode.isBlank()) {
            return null;
        }
        return deviceMapper.selectOne(Wrappers.<Device>lambdaQuery()
                .eq(Device::getDeviceCode, deviceCode).last("limit 1"));
    }

    /**
     * 记录一次开关闸动作（真实项目这里下发硬件指令）
     */
    public void record(String deviceCode, Long lotId, String plateNo, Integer direction,
                       Integer source, boolean success, String message) {
        GateRecord record = new GateRecord();
        record.setDeviceCode(deviceCode);
        record.setLotId(lotId);
        record.setPlateNo(plateNo);
        record.setDirection(direction);
        record.setSource(source == null ? 1 : source);
        record.setResult(success ? 1 : 0);
        record.setMessage(message);
        record.setCreateTime(LocalDateTime.now());
        gateRecordMapper.insert(record);
        log.info("[道闸] 设备={}, 车牌={}, 方向={}, 结果={}, 说明={}",
                deviceCode, plateNo, direction, success ? "开闸" : "拒绝", message);
    }

    /**
     * 心跳：更新在线状态与最后心跳时间
     */
    public boolean touch(String deviceCode) {
        Device device = getByCode(deviceCode);
        if (device == null) {
            return false;
        }
        Device update = new Device();
        update.setId(device.getId());
        update.setStatus(1);
        update.setLastHeartbeat(LocalDateTime.now());
        deviceMapper.updateById(update);
        return true;
    }

    /**
     * 最近开关闸记录
     */
    public List<GateRecord> recentRecords(int limit) {
        return gateRecordMapper.selectList(Wrappers.<GateRecord>lambdaQuery()
                .orderByDesc(GateRecord::getId)
                .last("limit " + Math.min(Math.max(limit, 1), 100)));
    }
}
