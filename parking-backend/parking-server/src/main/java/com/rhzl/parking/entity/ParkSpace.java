package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 车位
 */
@Data
@TableName("park_space")
public class ParkSpace {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long lotId;
    private Long areaId;
    private String spaceNo;
    /** 1 普通 2 充电 3 无障碍 4 月租 */
    private Integer spaceType;
    /** 0 空闲 1 占用 2 维修 */
    private Integer status;
    /** 当前占用车牌 */
    private String plateNo;
}
