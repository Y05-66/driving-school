package com.drivingschool.coach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 教练创建请求DTO（数据传输对象）
 * 用于接收前端新增教练时提交的表单数据，包含教练基本信息和登录账号信息。
 * 创建时会在系统中同时创建教练记录和对应的系统登录账号（角色COACH），并建立关联。
 */
@Data
public class CoachCreateDTO {

    /** 教练姓名，必填 */
    @NotBlank(message = "教练姓名不能为空")
    private String name;

    /** 手机号码，必填，用于登录和联系 */
    @NotBlank(message = "教练手机号不能为空")
    private String phone;

    /** 身份证号码，选填 */
    private String idCard;

    /** 性别，选填，0-女 1-男 */
    private Integer gender;

    /** 教练类型，选填，如"C1"、"C2"等 */
    private String coachType;

    /** 教练证号，选填 */
    private String licenseNo;

    /** 教练证有效期，选填 */
    private LocalDate licenseExpire;

    /** 从业年限，选填 */
    private Integer experienceYears;

    /** 登录用户名，必填，长度限制4-20位，用于创建系统登录账号 */
    @NotBlank(message = "登录用户名不能为空")
    @Size(min = 4, max = 20, message = "用户名长度4-20位")
    private String username;

    /** 登录密码，必填，长度限制6-20位，用于创建系统登录密码 */
    @NotBlank(message = "登录密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度6-20位")
    private String password;
}