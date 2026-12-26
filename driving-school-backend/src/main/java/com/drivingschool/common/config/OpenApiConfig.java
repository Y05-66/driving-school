package com.drivingschool.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档配置
 * 定义 Swagger 页面标题与 API 文档描述信息
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI drivingSchoolOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("驾校管理系统接口文档")
                .description("驾校管理系统后端 API 文档（学员 / 教练 / 财务 / 考试 / 预约等业务模块）")
                .version("1.0.0"));
    }
}