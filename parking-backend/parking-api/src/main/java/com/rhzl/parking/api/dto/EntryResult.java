package com.rhzl.parking.api.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入场结果
 */
@Data
public class EntryResult {

    private boolean openGate;
    private boolean success;
    private String plateNo;
    private Long recordId;
    private String spaceNo;
    private LocalDateTime entryTime;
    private String message;

    public static EntryResult ok(String plateNo, Long recordId, String spaceNo, LocalDateTime entryTime, String message) {
        EntryResult result = new EntryResult();
        result.setSuccess(true);
        result.setOpenGate(true);
        result.setPlateNo(plateNo);
        result.setRecordId(recordId);
        result.setSpaceNo(spaceNo);
        result.setEntryTime(entryTime);
        result.setMessage(message);
        return result;
    }

    public static EntryResult reject(String plateNo, String message) {
        EntryResult result = new EntryResult();
        result.setSuccess(false);
        result.setOpenGate(false);
        result.setPlateNo(plateNo);
        result.setMessage(message);
        return result;
    }
}
