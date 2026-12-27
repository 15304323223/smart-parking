package com.rhzl.parking.common.enums;

/**
 * 停车记录状态
 */
public enum RecordStatus {

    ON_SITE(0, "在场"),
    EXITED(1, "已出场");

    private final int code;
    private final String desc;

    RecordStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
