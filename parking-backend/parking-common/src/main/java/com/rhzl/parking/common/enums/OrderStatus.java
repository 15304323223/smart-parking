package com.rhzl.parking.common.enums;

/**
 * 停车订单状态
 */
public enum OrderStatus {

    UNPAID(0, "待支付"),
    PAID(1, "已支付"),
    CLOSED(2, "已关闭"),
    REFUNDED(3, "已退款");

    private final int code;
    private final String desc;

    OrderStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static String descOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (OrderStatus status : values()) {
            if (status.code == code) {
                return status.desc;
            }
        }
        return "";
    }
}
