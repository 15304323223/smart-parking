package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 车场区域 / 楼层
 */
@Data
@TableName("park_area")
public class ParkArea {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long lotId;
    private String areaName;
    private Integer floorNo;
}
