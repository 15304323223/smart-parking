package com.rhzl.parking.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 入场指令（设备上报 / 后台手工触发）
 */
@Data
public class EntryCommand {

    @NotBlank(message = "车场编码不能为空")
    private String lotCode;

    @NotBlank(message = "车牌号不能为空")
    private String plateNo;

    /** 通道设备编码，可为空 */
    private String deviceCode;

    /** 来源：1 设备上报 2 后台手工 */
    private Integer source = 1;
}
