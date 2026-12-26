package com.drivingschool.system.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新个人信息DTO（数据传输对象）
 * <p>
 * 用于用户修改自己的真实姓名和电话号码，
 * 所有已登录角色（管理员/前台/教练/学员）均可调用。
 * 用户名、角色、权限字段不允许修改。
 * </p>
 */
@Data
public class UpdateProfileDTO {

    /** 真实姓名，可选，最长30个字符 */
    @Size(max = 30, message = "姓名长度不能超过30个字符")
    private String realName;

    /** 手机号码，可选，最长20个字符 */
    @Size(max = 20, message = "电话长度不能超过20个字符")
    private String phone;
}