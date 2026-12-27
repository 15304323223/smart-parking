package com.rhzl.parking.common.util;

import java.util.regex.Pattern;

/**
 * 车牌工具类
 */
public final class PlateUtil {

    /**
     * 兼容普通车牌、新能源车牌（8 位）
     */
    private static final Pattern PLATE_PATTERN =
            Pattern.compile("^[京津沪渝冀豫云辽黑湘皖鲁新苏浙赣鄂桂甘晋蒙陕吉闽贵粤青藏川宁琼使领][A-HJ-NP-Z][A-HJ-NP-Z0-9]{4,5}[A-HJ-NP-Z0-9挂学警港澳]$");

    private PlateUtil() {
    }

    /**
     * 车牌标准化：去空格、去中间点、转大写
     */
    public static String normalize(String plateNo) {
        if (plateNo == null) {
            return null;
        }
        return plateNo.replaceAll("[\\s·.]", "").toUpperCase();
    }

    public static boolean isValid(String plateNo) {
        String plate = normalize(plateNo);
        return plate != null && PLATE_PATTERN.matcher(plate).matches();
    }
}
