package com.jubensha.store.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * SpringDoc OpenAPI 配置：按业务模块分组，便于前端与测试同学按模块查阅。
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI storeOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("剧本杀门店预约管理系统 API")
                        .version("1.0.0")
                        .description("""
                                剧本杀门店运营平台后端接口。

                                **通用约定**
                                - 统一前缀 /api/v1，统一响应体 Result{code,message,data,traceId,timestamp}，code=0 表示成功
                                - 分页请求：page(从1开始) / size(≤100) / sortBy / sortOrder
                                - 分页响应：{records,total,page,size,pages}
                                - 鉴权：Authorization: Bearer token
                                - 幂等：写接口（下单/支付/报名/核销/领券）需携带 X-Idem-Key: uuid
                                - 错误码定义见 com.jubensha.store.common.enums.ErrorCode
                                """)
                        .contact(new Contact().name("jubensha-team").email("dev@jubensha.local"))
                        .license(new License().name("MIT")))
                .servers(List.of(new Server().url("/").description("当前服务")))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("登录接口返回的 accessToken")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }

    private GroupedOpenApi group(String name, String... paths) {
        return GroupedOpenApi.builder().group(name).pathsToMatch(paths).build();
    }

    @Bean
    public GroupedOpenApi authApi() {
        return group("01-认证与用户", "/api/v1/auth/**", "/api/v1/users/**", "/api/v1/roles/**",
                "/api/v1/permissions/**");
    }

    @Bean
    public GroupedOpenApi scriptApi() {
        return group("02-剧本库", "/api/v1/scripts/**");
    }

    @Bean
    public GroupedOpenApi groupApi() {
        return group("03-拼局预约", "/api/v1/groups/**");
    }

    @Bean
    public GroupedOpenApi orderApi() {
        return group("04-订单支付", "/api/v1/orders/**", "/api/v1/sessions/**");
    }

    @Bean
    public GroupedOpenApi dmApi() {
        return group("05-DM排班", "/api/v1/dms/**");
    }

    @Bean
    public GroupedOpenApi memberApi() {
        return group("06-会员营销", "/api/v1/members/**", "/api/v1/coupons/**",
                "/api/v1/member-levels/**", "/api/v1/recharge-rules/**");
    }

    @Bean
    public GroupedOpenApi communityApi() {
        return group("07-社区榜单", "/api/v1/reviews/**", "/api/v1/carpools/**", "/api/v1/rankings/**");
    }

    @Bean
    public GroupedOpenApi statisticsApi() {
        return group("08-经营统计", "/api/v1/statistics/**");
    }

    @Bean
    public GroupedOpenApi systemApi() {
        return group("09-系统管理", "/api/v1/system/**");
    }
}
