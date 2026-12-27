package com.rhzl.parking.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档：http://localhost:8080/swagger-ui/index.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI parkingOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("智慧停车系统 API")
                .description("车场管理 / 出入场 / 计费 / 支付 / 车主端小程序接口")
                .version("v1.0.0"));
    }
}
