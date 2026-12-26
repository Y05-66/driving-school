package com.drivingschool.checkin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drivingschool.checkin.entity.CheckInRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 签到记录Mapper接口
 * 对应实体类：{@link CheckInRecord}（check_in_record表）
 * 提供学员学时签到记录的数据库CRUD操作，继承MyBatis-Plus的BaseMapper获得通用增删改查能力
 */
@Mapper
public interface CheckInRecordMapper extends BaseMapper<CheckInRecord> {
}