package com.rhzl.parking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rhzl.parking.entity.ParkingRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface ParkingRecordMapper extends BaseMapper<ParkingRecord> {

    /**
     * 今日按时段（小时）统计入场车次
     */
    @Select("select hour(entry_time) as h, count(*) as c from parking_record "
            + "where entry_time >= #{start} and entry_time < #{end} group by hour(entry_time)")
    List<Map<String, Object>> countEntryByHour(@Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);

    /**
     * 今日按时段（小时）统计出场车次
     */
    @Select("select hour(exit_time) as h, count(*) as c from parking_record "
            + "where exit_time >= #{start} and exit_time < #{end} group by hour(exit_time)")
    List<Map<String, Object>> countExitByHour(@Param("start") LocalDateTime start,
                                              @Param("end") LocalDateTime end);
}
