package com.jubensha.store.common.config;

import com.jubensha.store.common.security.CurrentUserArgumentResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;
import java.util.List;

/**
 * Web MVC 配置：自定义参数解析器 + 上传文件静态映射。
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final CurrentUserArgumentResolver currentUserArgumentResolver;
    private final AppProperties appProperties;

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserArgumentResolver);
    }

    /**
     * 把上传目录暴露为静态资源。
     * 路径转成 URI 形式（file:///C:/...），避免 Windows 反斜杠导致的解析问题。
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        AppProperties.Upload upload = appProperties.getUpload();
        String location = Paths.get(upload.getDir()).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler(upload.getUrlPrefix() + "/**")
                .addResourceLocations(location);
    }
}
