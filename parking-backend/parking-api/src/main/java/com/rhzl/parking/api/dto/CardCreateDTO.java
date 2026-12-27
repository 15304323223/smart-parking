package com.rhzl.parking.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 月卡办理 / 续费入参
 */
@Data
public class CardCreateDTO {

    @NotBlank(message = "车牌号不能为空")
    private String plateNo;

    @NotNull(message = "车场不能为空")
    private Long lotId;

    @Min(value = 1, message = "购买月数至少 1 个月")
    private Integer months = 1;

    /** 金额，不传则按 300 元/月 计算 */
    private BigDecimal amount;

    private String remark;
}
