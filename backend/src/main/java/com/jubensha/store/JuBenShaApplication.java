package com.jubensha.store;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 剧本杀门店预约管理系统启动类。
 *
 * @author jubensha-team
 */
@SpringBootApplication
@ConfigurationPropertiesScan("com.jubensha.store")
@MapperScan("com.jubensha.store.**.mapper")
@EnableTransactionManagement(proxyTargetClass = true)
@EnableScheduling
// proxyTargetClass = true：@Async/@Transactional 统一使用 CGLIB 代理，
// 避免「实现接口的类」被 JDK 动态代理包装后无法按具体类型注入（如 OperLogService 实现 OperLogRecorder）
@EnableAsync(proxyTargetClass = true)
public class JuBenShaApplication {

    public static void main(String[] args) {
        SpringApplication.run(JuBenShaApplication.class, args);
    }
}
