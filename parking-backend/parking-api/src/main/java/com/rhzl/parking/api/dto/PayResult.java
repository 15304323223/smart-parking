package com.rhzl.parking.api.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 支付结果
 */
@Data
public class PayResult {

    private boolean success;
    private boolean openGate;
    private String orderNo;
    private BigDecimal paidAmount;
    private String message;

    public static PayResult ok(String orderNo, BigDecimal paidAmount, boolean openGate, String message) {
        PayResult result = new PayResult();
        result.setSuccess(true);
        result.setOrderNo(orderNo);
        result.setPaidAmount(paidAmount);
        result.setOpenGate(openGate);
        result.setMessage(message);
        return result;
    }
}
