package com.drivingschool.exam.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 考试报名记录视图对象
 * <p>
 * 将报名记录与考试安排、学员信息合并返回，
 * 供教练查看名下学员考试安排的列表展示使用。
 * </p>
 */
@Data
public class ExamEnrollmentVO {

    /** 报名记录ID */
    private Long id;

    /** 学员ID */
    private Long studentId;

    /** 学员姓名 */
    private String studentName;

    /** 考试ID */
    private Long examId;

    /** 考试类型（如：科目一、科目二、科目三、科目四） */
    private String examType;

    /** 适用车型（如：C1、C2） */
    private String applyType;

    /** 考试日期 */
    private LocalDate examDate;

    /** 考试地点 */
    private String examLocation;

    /** 报名时间 */
    private LocalDateTime applyTime;

    /** 报名状态（0-待审核 1-已通过 2-未通过） */
    private Integer status;

    /** 考试成绩，未考试时为null */
    private Integer score;
}