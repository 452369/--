package com.jubensha.store.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 应用级配置（application.yml -> app.*）。
 */
@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Idempotent idempotent = new Idempotent();
    private Trace trace = new Trace();
    private Cors cors = new Cors();
    private Redis redis = new Redis();
    private Upload upload = new Upload();

    /**
     * 键值存储开关。
     * true（默认）= 使用 Redis，适配多实例部署；
     * false = 使用 JVM 内存实现，本地/单机无需安装 Redis 即可跑通全部业务流程。
     */
    @Data
    public static class Redis {
        private boolean enabled = true;
    }

    @Data
    public static class Idempotent {
        private boolean enabled = true;
        /** 幂等键保留时长（秒） */
        private long expireSeconds = 600L;
    }

    @Data
    public static class Trace {
        private String header = "X-Trace-Id";
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://localhost:5174");
    }

    /** 文件上传（头像） */
    @Data
    public static class Upload {
        /** 本地存储根目录，相对项目工作目录 */
        private String dir = System.getProperty("user.dir") + "/uploads";
        /** 对外访问前缀，需与 SecurityConfig / Vite 代理保持一致 */
        private String urlPrefix = "/api/v1/files";
        /** 单文件上限（字节），默认 5MB */
        private long maxSizeBytes = 5 * 1024 * 1024L;
        /** 图片最大边长，防止图片炸弹 */
        private int maxDimension = 4096;
    }
}
