package com.drivingschool.coach.controller;

import com.drivingschool.common.exception.BusinessException;
import com.drivingschool.common.result.R;
import com.drivingschool.coach.entity.Coach;
import com.drivingschool.coach.entity.CoachPerformance;
import com.drivingschool.coach.service.CoachPerformanceService;
import com.drivingschool.coach.service.CoachService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 教练绩效控制器
 * 提供绩效计算、查询和排名的RESTful接口
 * <p>
 * 接口权限说明：
 * - 计算月度绩效：仅管理员（ADMIN）、前台（STAFF）
 * - 绩效排名：管理员、前台可查看全部，教练只能看到自己的绩效（数据行级过滤）
 * - 单教练绩效：管理员、前台、教练可访问，教练只能访问自己的绩效记录
 * </p>
 *
 * @author drivingschool
 */
@Tag(name = "教练绩效")
@RestController
@RequestMapping("/coaches/performance")
@RequiredArgsConstructor
public class CoachPerformanceController {

    /** 绩效服务，处理绩效计算和排名的核心业务逻辑 */
    private final CoachPerformanceService performanceService;

    /** 教练服务，用于查询当前登录教练的教练信息 */
    private final CoachService coachService;

    /**
     * 计算指定月份的教练绩效
     * 触发从lesson、exam、coach_evaluation表汇总数据并计算综合得分
     *
     * @param month 统计月份，格式：YYYY-MM
     * @return 计算完成的绩效记录数
     */
    @Operation(summary = "计算月度绩效")
    @PostMapping("/calculate")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public R<Integer> calculate(@RequestParam String month) {
        int count = performanceService.calculate(month);
        return R.ok(count);
    }

    /**
     * 查询教练的绩效记录
     * 根据教练ID查询其所有月份的绩效数据
     * <p>
     * 权限说明：管理员/前台可查询任意教练；教练只能查询自己的绩效记录。
     * </p>
     *
     * @param id             教练ID
     * @param authentication Spring Security认证对象，包含当前用户身份和角色信息
     * @return 该教练的所有绩效记录列表
     */
    @Operation(summary = "查询教练绩效记录")
    @GetMapping("/coach/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','COACH')")
    public R<List<CoachPerformance>> getByCoachId(@PathVariable Long id, Authentication authentication) {
        // 教练只能查看自己的绩效记录
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        if ("ROLE_COACH".equals(role)) {
            Long userId = (Long) authentication.getPrincipal();
            Coach coach = coachService.getByUserId(userId);
            if (coach == null || !coach.getId().equals(id)) {
                throw new BusinessException("无权查看其他教练的绩效");
            }
        }
        List<CoachPerformance> list = performanceService.getByCoachId(id);
        return R.ok(list);
    }

    /**
     * 获取指定月份的教练绩效排名
     * 按综合得分从高到低排列
     * <p>
     * 权限说明：管理员/前台查看全员排名；教练仅能查看自己的绩效（行级过滤）。
     * </p>
     *
     * @param month         统计月份，格式：YYYY-MM
     * @param authentication Spring Security认证对象，包含当前用户身份和角色信息
     * @return 按得分排序的绩效记录列表
     */
    @Operation(summary = "教练绩效排名")
    @GetMapping("/ranking")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','COACH')")
    public R<List<CoachPerformance>> getRanking(@RequestParam String month, Authentication authentication) {
        // 教练角色行级过滤：只返回教练本人的绩效记录
        Long coachId = null;
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        if ("ROLE_COACH".equals(role)) {
            Long userId = (Long) authentication.getPrincipal();
            Coach coach = coachService.getByUserId(userId);
            if (coach != null) {
                coachId = coach.getId();
            }
        }
        List<CoachPerformance> ranking = performanceService.getRanking(month, coachId);
        return R.ok(ranking);
    }
}