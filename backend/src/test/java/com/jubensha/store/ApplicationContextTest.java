package com.jubensha.store;

import com.jubensha.store.group.service.GroupService;
import com.jubensha.store.order.service.OrderService;
import com.jubensha.store.order.service.settlement.SettlementEngine;
import com.jubensha.store.session.service.SessionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 上下文装配集成测试。
 *
 * <p>使用 H2 内存库 + 关闭 Flyway，只验证：Spring 容器能完整启动、没有循环依赖、
 * 所有 Service/Mapper/Controller Bean 都能装配成功（这是编译期无法发现的错误）。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@DisplayName("Spring 上下文装配")
class ApplicationContextTest {

    @Autowired
    private ApplicationContext context;

    @Test
    @DisplayName("容器可启动且核心 Service Bean 齐备")
    void contextLoadsWithCoreServices() {
        assertThat(context.getBean(GroupService.class)).isNotNull();
        assertThat(context.getBean(OrderService.class)).isNotNull();
        assertThat(context.getBean(SessionService.class)).isNotNull();
        assertThat(context.getBean(SettlementEngine.class)).isNotNull();
        // 结算引擎的三个策略必须全部注册
        assertThat(context.getBeansOfType(com.jubensha.store.order.service.settlement.PromotionStrategy.class))
                .hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    @DisplayName("Mapper 与安全组件装配成功")
    void mappersAndSecurityBeansPresent() {
        assertThat(context.getBean(com.jubensha.store.user.mapper.SysUserMapper.class)).isNotNull();
        assertThat(context.getBean(com.jubensha.store.group.mapper.ScriptGroupMapper.class)).isNotNull();
        assertThat(context.getBean(com.jubensha.store.order.mapper.OrderMapper.class)).isNotNull();
        assertThat(context.getBean("passwordEncoder")).isNotNull();
        assertThat(context.getBean("securityFilterChain")).isNotNull();
    }

    @Test
    @DisplayName("所有 REST 控制器注册成功（接口未漏注册）")
    void restControllersRegistered() {
        var controllers = context.getBeansWithAnnotation(RestController.class);
        assertThat(controllers).hasSizeGreaterThanOrEqualTo(15);
        assertThat(controllers.values())
                .anyMatch(bean -> bean.getClass().getSimpleName().contains("OrderController"))
                .anyMatch(bean -> bean.getClass().getSimpleName().contains("GroupController"))
                .anyMatch(bean -> bean.getClass().getSimpleName().contains("DmController"));
    }

    @Test
    @DisplayName("OpenAPI 文档对象可生成")
    void openApiGenerated() {
        assertThat(context.getBean(io.swagger.v3.oas.models.OpenAPI.class)).isNotNull();
    }
}
