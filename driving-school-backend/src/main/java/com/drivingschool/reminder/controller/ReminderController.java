package com.drivingschool.reminder.controller;

import com.drivingschool.common.exception.BusinessException;
import com.drivingschool.common.result.R;
import com.drivingschool.reminder.entity.Reminder;
import com.drivingschool.reminder.service.ReminderService;
import com.drivingschool.system.entity.SysUser;
import com.drivingschool.system.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 自动提醒控制器
 * <p>
 * 提供提醒相关的RESTful API接口，包括查看我的提醒、取消提醒、创建提醒等操作。
 * </p>
 *
 * @author drivingschool
 * @since 1.0.0
 */
@Tag(name = "自动提醒")
@RestController
@RequestMapping("/reminders")
@RequiredArgsConstructor
public class ReminderController {

    /** 提醒服务，处理提醒创建和管理的核心业务逻辑 */
    private final ReminderService reminderService;

    /** 用户服务，用于校验当前用户角色（IDOR防护） */
    private final SysUserService sysUserService;

    /**
     * 获取当前用户的提醒列表
     * <p>
     * 查询当前登录用户的所有提醒，按提醒时间倒序排列。
     * </p>
     *
     * @param authentication Spring Security认证对象
     * @return 提醒列表
     */
    @Operation(summary = "获取我的提醒")
    @GetMapping("/my")
    public R<List<Reminder>> getMyReminders(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        List<Reminder> list = reminderService.getByUserId(userId);
        return R.ok(list);
    }

    /**
     * 取消提醒
     * <p>
     * 取消指定的待发送提醒。
     * 只有状态为"待发送"的提醒才能被取消。
     * </p>
     *
     * @param id 提醒ID
     * @return 取消后的提醒信息
     */
    @Operation(summary = "取消提醒")
    @PutMapping("/{id}/cancel")
    public R<Reminder> cancel(@PathVariable Long id, Authentication authentication) {
        // 归属校验：仅提醒的目标用户或管理/前台可取消（IDOR 防护）
        Long userId = (Long) authentication.getPrincipal();
        Reminder reminder = reminderService.getById(id);
        if (reminder == null) {
            throw new BusinessException("提醒不存在");
        }
        SysUser user = sysUserService.getById(userId);
        String role = user != null ? user.getRole() : "STUDENT";
        boolean isManager = "ADMIN".equals(role) || "STAFF".equals(role);
        if (!isManager && !userId.equals(reminder.getTargetUserId())) {
            throw new BusinessException("无权操作他人提醒");
        }
        Reminder result = reminderService.cancel(id);
        return R.ok(result);
    }

    /**
     * 管理员创建提醒
     * <p>
     * 管理员手动创建提醒，可以指定目标用户、提醒类型、内容等。
     * </p>
     *
     * @param reminder 提醒信息
     * @return 创建成功的提醒信息
     */
    @Operation(summary = "创建提醒")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public R<Reminder> create(@RequestBody Reminder reminder) {
        Reminder created = reminderService.create(reminder);
        return R.ok(created);
    }
}