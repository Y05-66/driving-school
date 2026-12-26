package com.drivingschool.coach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drivingschool.coach.entity.CoachSchedule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 教练排班Mapper接口
 * 对应实体类：{@link CoachSchedule}（coach_schedule表）
 * 提供教练排班记录的数据库CRUD操作，继承MyBatis-Plus的BaseMapper获得通用增删改查能力
 */
@Mapper
public interface CoachScheduleMapper extends BaseMapper<CoachSchedule> {
}