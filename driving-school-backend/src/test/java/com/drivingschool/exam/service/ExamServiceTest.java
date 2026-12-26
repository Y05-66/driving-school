package com.drivingschool.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drivingschool.common.exception.BusinessException;
import com.drivingschool.exam.entity.Exam;
import com.drivingschool.exam.entity.ExamEnrollment;
import com.drivingschool.exam.mapper.ExamEnrollmentMapper;
import com.drivingschool.exam.mapper.ExamMapper;
import com.drivingschool.student.mapper.StudentMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ExamService#enroll} 并发兜底逻辑单元测试。
 * <p>
 * 覆盖目标（考试报名属于并发敏感链路）：
 * - 悲观行锁入口（selectByIdForUpdate 必须被调用）
 * - 重复报名校验（状态 0/1）
 * - 名额上限校验（enrolledCount >= maxCandidates）
 * - 补考次数与补考间隔规则
 * - 数据库唯一约束兜底（DuplicateKeyException → 友好提示）
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class ExamServiceTest {

    @Mock
    private ExamMapper examMapper;
    @Mock
    private ExamEnrollmentMapper enrollmentMapper;
    @Mock
    private StudentMapper studentMapper;

    @InjectMocks
    private ExamService examService;

    private Exam exam;

    @BeforeEach
    void setUp() {
        exam = new Exam();
        exam.setId(1L);
        exam.setExamType("SUBJECT_2");
        exam.setExamDate(LocalDate.of(2026, 1, 15));
        exam.setMaxCandidates(10);
        exam.setApplyType("C1");
    }

    @Test
    @DisplayName("考试不存在时抛出业务异常且不执行插入")
    void enroll_whenExamNotFound_shouldThrow() {
        when(examMapper.selectByIdForUpdate(1L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> examService.enroll(1L, 1001L));

        assertEquals("考试安排不存在", exception.getMessage());
        verify(examMapper).selectByIdForUpdate(1L);
        verify(enrollmentMapper, never()).insert(any(ExamEnrollment.class));
    }

    @Test
    @DisplayName("重复报名（状态0/1已存在）时抛出业务异常")
    void enroll_whenDuplicate_shouldThrow() {
        when(examMapper.selectByIdForUpdate(1L)).thenReturn(exam);
        when(enrollmentMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> examService.enroll(1L, 1001L));

        assertEquals("已报名该考试，不可重复报名", exception.getMessage());
        verify(examMapper).selectByIdForUpdate(1L);
        verify(enrollmentMapper, never()).insert(any(ExamEnrollment.class));
    }

    @Test
    @DisplayName("名额已满时（报名数达到上限）抛出业务异常")
    void enroll_whenQuotaFull_shouldThrow() {
        exam.setMaxCandidates(5);
        when(examMapper.selectByIdForUpdate(1L)).thenReturn(exam);
        // 第一次调用返回重复检查结果0，第二次调用返回名额统计结果5
        when(enrollmentMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 5L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> examService.enroll(1L, 1001L));

        assertEquals("名额已满", exception.getMessage());
        verify(examMapper).selectByIdForUpdate(1L);
        verify(enrollmentMapper, never()).insert(any(ExamEnrollment.class));
    }

    @Test
    @DisplayName("同科目补考次数达上限时抛出业务异常")
    void enroll_whenRetakeLimitExceeded_shouldThrow() {
        when(examMapper.selectByIdForUpdate(1L)).thenReturn(exam);
        // 重复检查0、名额统计0、补考次数统计=上限MAX_RETAKE_COUNT
        when(enrollmentMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L, 5L);
        // 同科目考试存在，触发补考统计逻辑
        Exam sameTypeExam = new Exam();
        sameTypeExam.setId(2L);
        sameTypeExam.setExamType("SUBJECT_2");
        when(examMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(sameTypeExam));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> examService.enroll(1L, 1001L));

        assertEquals("该科目补考次数已达上限", exception.getMessage());
        verify(examMapper).selectByIdForUpdate(1L);
        verify(enrollmentMapper, never()).insert(any(ExamEnrollment.class));
    }

    @Test
    @DisplayName("补考间隔不足时抛出业务异常（含错误码1004）")
    void enroll_whenRetakeIntervalTooShort_shouldThrow() {
        when(examMapper.selectByIdForUpdate(1L)).thenReturn(exam);
        // 重复检查0、名额统计0、补考次数统计1（存在一次失败记录）
        when(enrollmentMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L, 1L);
        Exam sameTypeExam = new Exam();
        sameTypeExam.setId(2L);
        sameTypeExam.setExamType("SUBJECT_2");
        when(examMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(sameTypeExam));
        // 上次失败发生在3天前（< RETAKE_INTERVAL_DAYS=10）
        ExamEnrollment lastFailed = new ExamEnrollment();
        lastFailed.setCreateTime(LocalDateTime.now().minusDays(3));
        when(enrollmentMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(lastFailed);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> examService.enroll(1L, 1001L));

        assertEquals(1004, exception.getCode());
        assertEquals("补考间隔不足10天", exception.getMessage());
        verify(enrollmentMapper, never()).insert(any(ExamEnrollment.class));
    }

    @Test
    @DisplayName("校验全部通过时成功插入报名记录（并发兜底完整）")
    void enroll_whenAllValid_shouldInsert() {
        when(examMapper.selectByIdForUpdate(1L)).thenReturn(exam);
        // 重复检查0、名额统计0
        when(enrollmentMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L);
        // 同类型考试为空，跳过补考规则
        when(examMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        examService.enroll(1L, 1001L);

        verify(examMapper).selectByIdForUpdate(1L);
        verify(enrollmentMapper).insert(any(ExamEnrollment.class));
    }

    @Test
    @DisplayName("唯一约束兜底：并发重复报名触发DuplicateKeyException时转为友好提示")
    void enroll_whenDuplicateKey_shouldTranslateToFriendlyMessage() {
        when(examMapper.selectByIdForUpdate(1L)).thenReturn(exam);
        when(enrollmentMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 0L);
        when(examMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());
        when(enrollmentMapper.insert(any(ExamEnrollment.class)))
                .thenThrow(new DuplicateKeyException("Duplicate entry '1-1001' for key 'uk_student_exam'"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> examService.enroll(1L, 1001L));

        assertEquals("报名失败，请重试", exception.getMessage());
        verify(enrollmentMapper).insert(any(ExamEnrollment.class));
    }
}