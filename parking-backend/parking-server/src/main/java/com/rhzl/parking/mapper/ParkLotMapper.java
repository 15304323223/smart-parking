package com.rhzl.parking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rhzl.parking.entity.ParkLot;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ParkLotMapper extends BaseMapper<ParkLot> {

    /**
     * 余位减一：条件更新，天然防超卖
     */
    @Update("update park_lot set free_space = free_space - 1, update_time = now() where id = #{lotId} and free_space > 0")
    int decreaseFreeSpace(@Param("lotId") Long lotId);

    /**
     * 余位加一，不超过总车位
     */
    @Update("update park_lot set free_space = least(free_space + 1, total_space), update_time = now() where id = #{lotId}")
    int increaseFreeSpace(@Param("lotId") Long lotId);
}
