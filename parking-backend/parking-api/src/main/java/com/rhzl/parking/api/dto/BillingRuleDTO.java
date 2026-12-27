package com.rhzl.parking.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 计费规则
 * 计费方式：入场后 freeMinutes 免费；超过后首 baseMinutes 收 basePrice；
 * 之后每 extraUnitMinutes（不足一单位按一单位）收 extraUnitPrice；单个 24 小时周期封顶 dailyCap。
 */
@Data
public class BillingRuleDTO {

    private Long id;
    private Long lotId;

    @NotNull(message = "免费时长不能为空")
    private Integer freeMinutes;

    @NotNull(message = "首段时长不能为空")
    private Integer baseMinutes;

    @NotNull(message = "首段价格不能为空")
    private BigDecimal basePrice;

    @NotNull(message = "续费单位时长不能为空")
    private Integer extraUnitMinutes;

    @NotNull(message = "续费单位价格不能为空")
    private BigDecimal extraUnitPrice;

    @NotNull(message = "24小时封顶价不能为空")
    private BigDecimal dailyCap;

    private Integer enabled = 1;
}
