package com.drivingschool.contract.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drivingschool.common.result.PageResult;
import com.drivingschool.common.result.R;
import com.drivingschool.coach.entity.Coach;
import com.drivingschool.coach.service.CoachService;
import com.drivingschool.coach.service.CoachStudentService;
import com.drivingschool.contract.entity.Contract;
import com.drivingschool.contract.service.ContractService;
import com.drivingschool.student.entity.Student;
import com.drivingschool.student.service.StudentService;
import com.drivingschool.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 电子合同控制器
 * <p>
 * 提供合同相关的RESTful API接口，包括合同的创建、查询、签署等操作。
 * </p>
 *
 * @author drivingschool
 * @since 1.0.0
 */
@Tag(name = "电子合同")
@RestController
@RequestMapping("/contracts")
@RequiredArgsConstructor
public class ContractController {

    /** 合同服务，处理合同创建、签署和查询的核心业务逻辑 */
    private final ContractService contractService;

    /** 学员服务，用于根据用户ID查找学员信息（IDOR防护） */
    private final StudentService studentService;

    /** 教练服务，用于根据用户ID查找教练信息（COACH行级过滤） */
    private final CoachService coachService;

    /** 教练学员分配服务，用于获取教练名下学员ID列表（COACH行级过滤） */
    private final CoachStudentService coachStudentService;

    /**
     * 创建合同
     * <p>
     * 创建新的电子合同，系统自动生成合同编号。
     * </p>
     *
     * @param contract 合同信息
     * @return 创建成功的合同信息
     */
    @Operation(summary = "创建合同")
    @PostMapping
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public R<Contract> create(@RequestBody Contract contract) {
        Contract created = contractService.create(contract);
        return R.ok(created);
    }

    /**
     * 根据ID获取合同详情
     * <p>
     * STUDENT 角色只能查看自己名下的合同，防止通过直接构造合同ID越权查看他人合同。
     * </p>
     *
     * @param id             合同ID
     * @param authentication 当前认证信息
     * @return 合同详情
     */
    @Operation(summary = "获取合同详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN','STUDENT','COACH')")
    public R<Contract> getById(@PathVariable Long id, Authentication authentication) {
        Contract contract = contractService.getById(id);
        checkStudentContractAccess(authentication, contract);
        checkCoachContractAccess(authentication, contract);
        return R.ok(contract);
    }

    /**
     * 根据学员ID获取合同列表
     * <p>
     * 查询指定学员的所有合同，按创建时间倒序排列。
     * STUDENT 角色只能查看自己名下的合同，忽略请求中的学员ID。
     * </p>
     *
     * @param studentId      学员ID
     * @param authentication 当前认证信息
     * @return 合同列表
     */
    @Operation(summary = "查询学员合同")
    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN','STUDENT','COACH')")
    public R<java.util.List<Contract>> getByStudentId(@PathVariable Long studentId, Authentication authentication) {
        // STUDENT 角色：强制使用当前用户关联的学员ID，防止越权查看他人合同
        studentId = resolveStudentId(authentication, studentId);
        // COACH 角色：只能查看自己名下学员的合同
        if (isCoach(authentication) && !isCoachOwnedStudent(authentication, studentId)) {
            throw new BusinessException("无权查看该合同");
        }
        java.util.List<Contract> list = contractService.getByStudentId(studentId);
        return R.ok(list);
    }

    /**
     * 下载合同
     * <p>
     * 将合同详情与完整内容生成为排版好的 HTML 文件供下载存档。
     * CELL 角色仅能下载自己名下的合同（复用 IDOR 校验）。
     * </p>
     *
     * @param id             合同ID
     * @param authentication 当前认证信息
     * @param response       HTTP 响应，用于输出合同文件
     * @throws IOException 输出流异常
     */
    @Operation(summary = "下载合同")
    @GetMapping("/{id}/download")
    @PreAuthorize("hasAnyRole('STUDENT','STAFF','ADMIN','COACH')")
    public void download(@PathVariable Long id, Authentication authentication, HttpServletResponse response) throws IOException {
        Contract contract = contractService.getById(id);
        checkStudentContractAccess(authentication, contract);
        checkCoachContractAccess(authentication, contract);

        String studentName = "";
        Student student = studentService.getById(contract.getStudentId());
        if (student != null) {
            studentName = student.getName();
        }

        String html = buildContractHtml(contract, studentName);
        response.setContentType(MediaType.TEXT_HTML_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String fileName = (contract.getContractNo() != null ? contract.getContractNo() : "contract-" + contract.getId()) + ".html";
        response.setHeader("Content-Disposition",
                "attachment; filename*=UTF-8''" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        response.getWriter().write(html);
    }

    /**
     * 生成合同 HTML 内容
     * <p>
     * 将合同元信息与完整条款内容渲染为可下载的合同文件。
     * </p>
     *
     * @param contract    合同实体
     * @param studentName 学员姓名
     * @return 合同 HTML 字符串
     */
    private String buildContractHtml(Contract contract, String studentName) {
        String status = switch (contract.getStatus() == null ? -1 : contract.getStatus()) {
            case 0 -> "待签署";
            case 1 -> "已签署";
            case 2 -> "已作废";
            default -> "未知";
        };
        String signedTime = contract.getSignedTime() == null ? "——"
                : contract.getSignedTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String createTime = contract.getCreateTime() == null ? "——"
                : contract.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String content = StringUtils.hasText(contract.getContent()) ? contract.getContent() : "（无合同内容）";

        return """
                <!DOCTYPE html>
                <html lang="zh-CN">
                <head>
                <meta charset="UTF-8">
                <title>%s</title>
                <style>
                  body { font-family: "Microsoft YaHei", "SimSun", sans-serif; margin: 40px; color: #333; }
                  h1 { text-align: center; font-size: 22px; margin-bottom: 24px; }
                  hr { border: none; border-top: 1px solid #ddd; margin: 16px 0; }
                  .meta { font-size: 14px; line-height: 2; margin-bottom: 16px; }
                  .content { line-height: 1.9; font-size: 14px; white-space: pre-wrap; word-break: break-all; }
                  .footer { margin-top: 48px; font-size: 13px; color: #888; text-align: right; }
                </style>
                </head>
                <body>
                <h1>培训合同</h1>
                <div class="meta">
                  <div>合同编号：%s</div>
                  <div>合同标题：%s</div>
                  <div>学员：%s（学员ID：%s）</div>
                  <div>报名类型：%s</div>
                  <div>合同金额：¥%s</div>
                  <div>合同状态：%s</div>
                  <div>签署时间：%s</div>
                  <div>创建时间：%s</div>
                </div>
                <hr>
                <div class="content">%s</div>
                <div class="footer">本文件由驾校管理系统自动生成，仅供存档参考。</div>
                </body>
                </html>
                """.formatted(
                contract.getTitle() == null ? "培训合同" : contract.getTitle(),
                contract.getContractNo() == null ? "" : contract.getContractNo(),
                contract.getTitle() == null ? "" : contract.getTitle(),
                studentName == null ? "" : studentName,
                contract.getStudentId() == null ? "" : contract.getStudentId(),
                contract.getApplyType() == null ? "" : contract.getApplyType(),
                contract.getAmount() == null ? "0" : contract.getAmount().toPlainString(),
                status,
                signedTime,
                createTime,
                escapeHtml(content));
    }

    /**
     * 转义 HTML 特殊字符
     * <p>
     * 防止合同内容中的特殊字符破坏下载文件的 HTML 结构。
     * </p>
     *
     * @param text 原始文本
     * @return 转义后的文本
     */
    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /**
     * 签署数据请求对象
     */
    @Data
    public static class SignRequest {
        /** 签署数据 */
        private String signData;
    }

    /**
     * 签署合同
     * <p>
     * 学员签署指定合同，需要提供签署数据。
     * 只有状态为"待签署"的合同才能被签署。
     * </p>
     *
     * @param id       合同ID
     * @param signData 签署数据（请求体）
     * @return 签署后的合同信息
     */
    @Operation(summary = "签署合同")
    @PutMapping("/{id}/sign")
    @PreAuthorize("hasAnyRole('STUDENT','STAFF','ADMIN')")
    public R<Contract> sign(@PathVariable Long id, @RequestBody SignRequest request, Authentication authentication) {
        Contract contract = contractService.sign(id, request.getSignData(), authentication);
        return R.ok(contract);
    }

    /**
     * 分页查询合同
     * <p>
     * 支持按学员ID、合同状态、关键词进行筛选。
     * </p>
     *
     * @param page      当前页码（默认1）
     * @param size      每页大小（默认10）
     * @param studentId 学员ID（可选）
     * @param status    合同状态（可选，0待签/1已签/2作废）
     * @param keyword   搜索关键词（可选）
     * @return 分页结果
     */
    @Operation(summary = "分页查询合同")
    @GetMapping
    @PreAuthorize("hasAnyRole('STAFF','ADMIN','STUDENT','COACH')")
    public R<PageResult<Contract>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            Authentication authentication) {
        // STUDENT 角色：强制使用当前用户关联的学员ID，防止越权查看他人合同
        studentId = resolveStudentId(authentication, studentId);
        // COACH 角色：仅返回自己名下学员的合同（行级过滤）
        List<Long> coachStudentIds = getCoachOwnedStudentIds(authentication);
        Page<Contract> result;
        if (studentId != null) {
            // 学生或管理员指定了学员ID：对COACH校验归属后走单学员查询
            if (isCoach(authentication) && !isCoachOwnedStudent(authentication, studentId)) {
                throw new BusinessException("无权查看该合同");
            }
            result = contractService.page(page, size, studentId, status, keyword);
        } else if (coachStudentIds != null) {
            // COACH 未指定学员ID：按名下学员ID列表过滤
            result = contractService.page(page, size, null, status, keyword, coachStudentIds);
        } else {
            result = contractService.page(page, size, null, status, keyword);
        }
        return R.ok(PageResult.of(result));
    }

    /**
     * 校验学员合同归属
     * <p>
     * STUDENT 角色只能查看自己名下的合同，防止通过构造合同ID越权访问。
     * </p>
     *
     * @param authentication 当前认证信息
     * @param contract       待校验的合同
     * @throws BusinessException 学员查看非本人合同时抛出
     */
    private void checkStudentContractAccess(Authentication authentication, Contract contract) {
        boolean isStudent = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
        if (!isStudent) {
            return;
        }
        Long userId = (Long) authentication.getPrincipal();
        Student student = studentService.getByUserId(userId);
        if (student == null || !student.getId().equals(contract.getStudentId())) {
            throw new BusinessException("无权查看该合同");
        }
    }

    /**
     * 解析当前学员ID
     * <p>
     * STUDENT 角色使用当前登录用户关联的学员ID，忽略请求中传入的学员ID；
     * STAFF/ADMIN 角色使用请求中传入的学员ID。
     * </p>
     *
     * @param authentication 当前认证信息
     * @param requestedId    请求中携带的学员ID
     * @return 解析后的学员ID
     */
    private Long resolveStudentId(Authentication authentication, Long requestedId) {
        boolean isStudent = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
        if (!isStudent) {
            return requestedId;
        }
        Long userId = (Long) authentication.getPrincipal();
        Student student = studentService.getByUserId(userId);
        if (student == null) {
            throw new BusinessException("当前用户未关联学员信息");
        }
        return student.getId();
    }

    /**
     * 判断当前用户是否为 COACH 角色
     *
     * @param authentication 当前认证信息
     * @return true 表示当前用户为教练
     */
    private boolean isCoach(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_COACH"));
    }

    /**
     * 获取当前教练名下学员ID列表
     * <p>
     * 非 COACH 角色返回 null（无需行级过滤）；
     * COACH 角色返回其名下的学员ID列表（可能为空列表）。
     * </p>
     *
     * @param authentication 当前认证信息
     * @return 教练名下学员ID列表；非教练返回 null
     */
    private List<Long> getCoachOwnedStudentIds(Authentication authentication) {
        if (!isCoach(authentication)) {
            return null;
        }
        Long userId = (Long) authentication.getPrincipal();
        Coach coach = coachService.getByUserId(userId);
        if (coach == null) {
            return java.util.Collections.emptyList();
        }
        return coachStudentService.getStudentIdsByCoachId(coach.getId());
    }

    /**
     * 校验当前 COACH 是否拥有该学员
     *
     * @param authentication 当前认证信息
     * @param studentId      待校验的学员ID
     * @return true 表示该学员在当前教练名下
     */
    private boolean isCoachOwnedStudent(Authentication authentication, Long studentId) {
        List<Long> ownedIds = getCoachOwnedStudentIds(authentication);
        return ownedIds != null && ownedIds.contains(studentId);
    }

    /**
     * 校验教练合同访问权限
     * <p>
     * COACH 角色只能查看自己名下学员的合同，防止越权访问。
     * </p>
     *
     * @param authentication 当前认证信息
     * @param contract       待校验的合同
     * @throws BusinessException 教练查看非名下学员合同时抛出
     */
    private void checkCoachContractAccess(Authentication authentication, Contract contract) {
        if (contract == null || !isCoach(authentication)) {
            return;
        }
        if (!isCoachOwnedStudent(authentication, contract.getStudentId())) {
            throw new BusinessException("无权查看该合同");
        }
    }
}