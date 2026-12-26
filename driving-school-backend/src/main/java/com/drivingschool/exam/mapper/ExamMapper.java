package com.drivingschool.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drivingschool.exam.entity.Exam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 考试Mapper接口
 * 对应实体类：{@link Exam}（exam表）
 * 提供考试信息的数据库CRUD操作，继承MyBatis-Plus的BaseMapper获得通用增删改查能力
 */
@Mapper
public interface ExamMapper extends BaseMapper<Exam> {

    /**
     * 锁定考试行（悲观锁）
     * <p>
     * 用于考试报名并发控制：同一场考试的所有并发报名事务
     * 先在此获取行锁并串行化，保证名额统计（enrolledCount <= maxCandidates）不受TOCTOU影响。
     * 配合 EXAM_ENROLLMENT 表的 uk_student_exam 唯一约束：
     * - 行锁兜底「不同学员并发抢超额名额」
     * - 唯一约束兜底「同一学员并发重复报名」
     */
    @Select("SELECT * FROM exam WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    Exam selectByIdForUpdate(@Param("id") Long id);
}