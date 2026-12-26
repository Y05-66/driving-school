package com.drivingschool.video.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drivingschool.video.entity.Video;
import org.apache.ibatis.annotations.Mapper;

/**
 * 教学视频Mapper接口
 * 对应实体类：{@link Video}（video表）
 * 提供教学视频的数据库CRUD操作，继承MyBatis-Plus的BaseMapper获得通用增删改查能力
 */
@Mapper
public interface VideoMapper extends BaseMapper<Video> {
}