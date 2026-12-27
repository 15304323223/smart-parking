package com.rhzl.parking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rhzl.parking.entity.ParkingOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface ParkingOrderMapper extends BaseMapper<ParkingOrder> {

    /**
     * 统计时间段内的实收金额
     */
    @Select("select ifnull(sum(paid_amount), 0) from parking_order where status = 1 "
            + "and pay_time >= #{start} and pay_time < #{end}")
    BigDecimal sumPaidAmount(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
