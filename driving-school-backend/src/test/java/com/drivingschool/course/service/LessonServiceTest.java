package com.drivingschool.course.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drivingschool.common.constant.Constants;
import com.drivingschool.common.exception.BusinessException;
import com.drivingschool.coach.mapper.CoachMapper;
import com.drivingschool.course.entity.Lesson;
import com.drivingschool.course.mapper.CourseMapper;
import com.drivingschool.course.mapper.LessonMapper;
import com.drivingschool.course.mapper.TimeSlotTemplateMapper;
import com.drivingschool.student.mapper.StudentMapper;
import com.drivingschool.student.service.StudentProgressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link LessonService#create} 并发兜底逻辑单元测试。
 * <p>
 * 覆盖目标（课程预约属于三方冲突并发敏感链路）：
 * - 教练/车辆/学员三方时间冲突校验（错误码 1002 与对应文案）
 * - 学员每日课时上限校验
 * - 成功预约时初始状态为待确认(0)
 * - 数据库唯一约束兜底（DuplicateKeyException → 友好提示）
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    @Mock
    private LessonMapper lessonMapper;
    @Mock
    private StudentMapper studentMapper;
    @Mock
    private CoachMapper coachMapper;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private TimeSlotTemplateMapper timeSlotTemplateMapper;
    @Mock
    private StudentProgressService studentProgressService;

    @InjectMocks
    private LessonService lessonService;

    private Lesson lesson;

    @BeforeEach
    void setUp() {
        lesson = new Lesson();
        lesson.setStudentId(1001L);
        lesson.setCoachId(2001L);
        lesson.setVehicleId(3001L);
        lesson.setCourseId(4001L);
        lesson.setLessonDate(LocalDate.of(2026, 1, 10));
        lesson.setStartTime(LocalTime.of(9, 0));
        lesson.setEndTime(LocalTime.of(10, 0));
    }

    @Test
    @DisplayName("教练该时段已有课程时抛出业务异常且不插入")
    void create_whenCoachConflict_shouldThrow() {
        when(lessonMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> lessonService.create(lesson));

        assertEquals(1002, exception.getCode());
        assertEquals("教练此时段已有课程", exception.getMessage());
        verify(lessonMapper, never()).insert(any(Lesson.class));
    }

    @Test
    @DisplayName("车辆该时段已被占用时抛出业务异常且不插入")
    void create_whenVehicleConflict_shouldThrow() {
        // 教练无冲突0、车辆冲突1
        when(lessonMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> lessonService.create(lesson));

        assertEquals(1002, exception.getCode());
        assertEquals("车辆此时段已被占用", exception.getMessage());
        verify(lessonMapper, never()).insert(any(Lesson.class));
    }

    @Test
    @DisplayName("学员该时段已有课程时抛出业务异常且不插入")
    void create_whenStudentConflict_shouldThrow() {
        // 教练无冲突0、车辆无冲突0、学员冲突1
        when(lessonMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L, 1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> lessonService.create(lesson));

        assertEquals(1002, exception.getCode());
        assertEquals("学员此时段已有课程", exception.getMessage());
        verify(lessonMapper, never()).insert(any(Lesson.class));
    }

    @Test
    @DisplayName("学员当日已约满每日上限时抛出业务异常且不插入")
    void create_whenDailyLimitReached_shouldThrow() {
        // 教练0、车辆0、学员0、当日课时=每日上限
        when(lessonMapper.selectCount(any(LambdaQueryWrapper.class)))
                .thenReturn(0L, 0L, 0L, (long) Constants.MAX_LESSONS_PER_DAY);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> lessonService.create(lesson));

        assertEquals("每日最多" + Constants.MAX_LESSONS_PER_DAY + "课时", exception.getMessage());
        verify(lessonMapper, never()).insert(any(Lesson.class));
    }

    @Test
    @DisplayName("校验全部通过时成功率插入且初始状态为待确认(0)")
    void create_whenAllValid_shouldInsertWithInitialStatus() {
        when(lessonMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L, 0L, 0L);

        lessonService.create(lesson);

        verify(lessonMapper).insert(lesson);
        assertEquals(0, lesson.getStatus());
    }

    @Test
    @DisplayName("唯一约束兜底：并发冲突触发DuplicateKeyException时转为友好提示")
    void create_whenDuplicateKey_shouldTranslateToFriendlyMessage() {
        when(lessonMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L, 0L, 0L);
        doThrow(new DuplicateKeyException("Duplicate entry")).when(lessonMapper).insert(any(Lesson.class));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> lessonService.create(lesson));

        assertEquals("该时段已被预约，请选择其他时段", exception.getMessage());
        verify(lessonMapper).insert(any(Lesson.class));
    }
}