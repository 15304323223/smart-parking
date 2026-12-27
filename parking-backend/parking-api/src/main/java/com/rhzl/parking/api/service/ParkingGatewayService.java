package com.rhzl.parking.api.service;

import com.rhzl.parking.api.dto.EntryCommand;
import com.rhzl.parking.api.dto.EntryResult;
import com.rhzl.parking.api.dto.ExitCommand;
import com.rhzl.parking.api.dto.ExitResult;

/**
 * 停车业务网关：设备接入模块与业务模块之间的唯一契约。
 * 由 parking-server 实现，parking-device 只依赖本接口，避免循环依赖。
 */
public interface ParkingGatewayService {

    /**
     * 车辆入场
     */
    EntryResult entry(EntryCommand command);

    /**
     * 车辆出场（生成订单或直接放行）
     */
    ExitResult exit(ExitCommand command);

    /**
     * 根据车场编码解析车场 ID（设备模块记录流水用）
     */
    Long resolveLotId(String lotCode);
}
