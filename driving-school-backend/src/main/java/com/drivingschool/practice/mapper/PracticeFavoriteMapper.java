package com.drivingschool.practice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drivingschool.practice.entity.PracticeFavorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 刷题收藏Mapper接口
 * 对应实体类：{@link PracticeFavorite}（practice_favorite表）
 * 提供学员刷题收藏记录的数据库CRUD操作，继承MyBatis-Plus的BaseMapper获得通用增删改查能力
 */
@Mapper
public interface PracticeFavoriteMapper extends BaseMapper<PracticeFavorite> {
}