package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 停车记录（出入场流水）
 * active_flag：在场时为 1，出场后置 NULL，配合唯一索引 (plate_no, active_flag) 保证同一车牌只有一条在场记录
 */
@Data
@TableName("parking_record")
public class ParkingRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long lotId;
    private String plateNo;
    private LocalDateTime entryTime;
    private String entryChannel;
    private String entryImage;
    private LocalDateTime exitTime;
    private String exitChannel;
    /** 0 在场 1 已出场 */
    private Integer status;
    private Integer activeFlag;
    private String orderNo;
    private LocalDateTime createTime;
}
