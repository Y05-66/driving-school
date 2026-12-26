package com.drivingschool.coach.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drivingschool.coach.dto.CoachCreateDTO;
import com.drivingschool.coach.entity.Coach;
import com.drivingschool.coach.mapper.CoachMapper;
import com.drivingschool.common.exception.BusinessException;
import com.drivingschool.system.entity.SysUser;
import com.drivingschool.system.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

/**
 * 教练管理服务类
 * <p>
 * 负责驾校教练信息的管理，包括：
 * - 教练信息的创建、查询、更新
 * - 教练状态管理（启用/禁用）
 * - 教练列表分页查询（支持按姓名、电话、教练类型、状态筛选）
 * - 教练驾照有效期检查（是否过期）
 * </p>
 */
@Service
@RequiredArgsConstructor
public class CoachService {

    /** 教练数据访问层 */
    private final CoachMapper coachMapper;

    /** 系统用户服务（用于创建教练登录账号） */
    private final SysUserService sysUserService;

    /**
     * 分页查询教练列表
     *
     * @param page      分页参数对象
     * @param name      教练姓名（模糊查询，可选）
     * @param phone     手机号（模糊查询，可选）
     * @param coachType 教练类型（可选，如"C1教练"、"C2教练"等）
     * @param status    教练状态（可选：1-启用 0-禁用）
     * @return 分页结果，按创建时间降序排列
     */
    public Page<Coach> page(Page<Coach> page, String name, String phone, String coachType, Integer status) {
        LambdaQueryWrapper<Coach> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(name != null, Coach::getName, name)
                .like(phone != null, Coach::getPhone, phone)
                .eq(coachType != null, Coach::getCoachType, coachType)
                .eq(status != null, Coach::getStatus, status)
                .orderByDesc(Coach::getCreateTime);
        return coachMapper.selectPage(page, wrapper);
    }

    /**
     * 根据ID获取教练详情
     *
     * @param id 教练ID
     * @return 教练实体，不存在时返回null
     */
    public Coach getById(Long id) {
        return coachMapper.selectById(id);
    }

    /**
     * 根据用户ID获取教练信息（用于当前登录用户关联查询）
     *
     * @param userId 系统用户ID
     * @return 教练实体，不存在时返回null
     */
    public Coach getByUserId(Long userId) {
        return coachMapper.selectOne(
                new LambdaQueryWrapper<Coach>().eq(Coach::getUserId, userId)
        );
    }

    /**
     * 批量获取未绑定账号的教练列表
     * <p>
     * 用于用户管理中为COACH角色账号选择关联的教练实体。
     * </p>
     *
     * @return userId为空的教练列表
     */
    public List<Coach> listUnbound() {
        return coachMapper.selectList(
                new LambdaQueryWrapper<Coach>().isNull(Coach::getUserId)
        );
    }

    /**
     * 将系统账号绑定到教练实体
     * <p>
     * 用于修复账号与业务实体之间的关联，校验要点：
     * 1. 教练实体必须存在
     * 2. 教练尚未绑定其他账号
     * 3. 目标账号必须存在且角色为COACH
     * </p>
     *
     * @param coachId 教练ID
     * @param userId  系统账号ID
     * @throws BusinessException 校验不通过时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void bindUser(Long coachId, Long userId) {
        Coach coach = coachMapper.selectById(coachId);
        if (coach == null) {
            throw new BusinessException("教练不存在");
        }
        if (coach.getUserId() != null) {
            throw new BusinessException("该教练已绑定账号");
        }
        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (!"COACH".equals(user.getRole())) {
            throw new BusinessException("账号角色不是教练，无法绑定");
        }
        coach.setUserId(userId);
        coachMapper.updateById(coach);
    }

    /**
     * 解除账号与教练实体的绑定
     * <p>
     * 由账号ID反查其绑定的教练记录并清空user_id。
     * </p>
     *
     * @param userId 系统账号ID
     * @throws BusinessException 账号未绑定教练时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void unbindUser(Long userId) {
        Coach coach = coachMapper.selectOne(
                new LambdaQueryWrapper<Coach>().eq(Coach::getUserId, userId)
        );
        if (coach == null) {
            throw new BusinessException("该账号未绑定教练");
        }
        coach.setUserId(null);
        coachMapper.updateById(coach);
    }

    /**
     * 创建教练记录
     * <p>
     * 业务规则：
     * 1. 教练姓名和手机号为必填字段
     * 2. 手机号全局唯一，不能重复注册
     * 3. 自动创建系统登录账号（角色为COACH），用户名密码来自表单
     * 4. 教练记录自动关联登录账号
     * 5. 新建教练默认状态为1（启用）
     * </p>
     *
     * @param dto 教练创建数据传输对象（包含教练基本信息和登录账号信息）
     * @throws BusinessException 必填字段缺失或手机号已注册时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void create(CoachCreateDTO dto) {
        // 必填字段验证
        if (!StringUtils.hasText(dto.getName())) {
            throw new BusinessException("教练姓名不能为空");
        }
        if (!StringUtils.hasText(dto.getPhone())) {
            throw new BusinessException("教练手机号不能为空");
        }
        // 检查手机号是否已存在
        Long count = coachMapper.selectCount(
                new LambdaQueryWrapper<Coach>().eq(Coach::getPhone, dto.getPhone())
        );
        if (count > 0) {
            throw new BusinessException("该手机号已注册为教练");
        }

        // 创建登录账号（角色设为COACH）
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(dto.getPassword());
        user.setRealName(dto.getName());
        user.setPhone(dto.getPhone());
        user.setRole("COACH");
        sysUserService.create(user);

        // 创建教练记录并关联登录账号
        Coach coach = new Coach();
        coach.setName(dto.getName());
        coach.setPhone(dto.getPhone());
        coach.setIdCard(dto.getIdCard());
        coach.setGender(dto.getGender());
        coach.setCoachType(dto.getCoachType());
        coach.setLicenseNo(dto.getLicenseNo());
        coach.setLicenseExpire(dto.getLicenseExpire());
        coach.setExperienceYears(dto.getExperienceYears());
        coach.setStatus(1);
        coach.setUserId(user.getId());
        coachMapper.insert(coach);
    }

    /**
     * 更新教练信息
     *
     * @param coach 教练实体（需包含ID）
     */
    // 使用事务保证教练信息更新的原子性，防止部分字段更新失败导致数据不一致
    @Transactional(rollbackFor = Exception.class)
    public void update(Coach coach) {
        coachMapper.updateById(coach);
    }

    /**
     * 更新教练状态（启用/禁用）
     *
     * @param id     教练ID
     * @param status 目标状态（1-启用 0-禁用）
     */
    public void updateStatus(Long id, Integer status) {
        Coach coach = new Coach();
        coach.setId(id);
        coach.setStatus(status);
        coachMapper.updateById(coach);
    }

    /**
     * 检查教练驾照是否已过期
     *
     * @param coachId 教练ID
     * @return true-已过期，false-未过期或无驾照信息
     */
    public boolean isLicenseExpired(Long coachId) {
        Coach coach = getById(coachId);
        return coach != null && coach.getLicenseExpire() != null && coach.getLicenseExpire().isBefore(LocalDate.now());
    }
}