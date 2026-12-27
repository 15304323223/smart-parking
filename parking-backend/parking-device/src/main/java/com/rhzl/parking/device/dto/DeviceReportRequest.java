package com.rhzl.parking.device.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 设备上报（相机识别到车牌后调用）
 */
@Data
public class DeviceReportRequest {

    /** 设备编码，如 GATE-IN-01 */
    private String deviceCode;

    @NotBlank(message = "车场编码不能为空")
    private String lotCode;

    @NotBlank(message = "车牌号不能为空")
    private String plateNo;

    /** 抓拍图片地址，可空 */
    private String imageUrl;
}
