package com.rhzl.parking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rhzl.parking.entity.ParkSpace;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ParkSpaceMapper extends BaseMapper<ParkSpace> {

    /**
     * 占用车位：条件更新，防止两个请求抢占同一车位
     */
    @Update("update park_space set status = 1, plate_no = #{plateNo} where id = #{spaceId} and status = 0")
    int occupy(@Param("spaceId") Long spaceId, @Param("plateNo") String plateNo);

    /**
     * 释放该车牌占用的车位
     */
    @Update("update park_space set status = 0, plate_no = null where lot_id = #{lotId} and plate_no = #{plateNo} and status = 1")
    int releaseByPlate(@Param("lotId") Long lotId, @Param("plateNo") String plateNo);
}
