package com.rhzl.parking.common.enums;

/**
 * 车位状态
 */
public enum SpaceStatus {

    FREE(0, "空闲"),
    OCCUPIED(1, "占用"),
    REPAIR(2, "维修");

    private final int code;
    private final String desc;

    SpaceStatus(int code, String desc) {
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
