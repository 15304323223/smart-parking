package com.rhzl.parking.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 出场指令
 */
@Data
public class ExitCommand {

    @NotBlank(message = "车场编码不能为空")
    private String lotCode;

    @NotBlank(message = "车牌号不能为空")
    private String plateNo;

    private String deviceCode;

    private Integer source = 1;
}
