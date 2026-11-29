package com.jubensha.store.common.file;

import com.jubensha.store.common.config.AppProperties;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

/**
 * 本地磁盘存储实现。
 *
 * <p>安全约定：</p>
 * <ol>
 *   <li>文件名完全由服务端生成（UUID），不使用 {@code getOriginalFilename()}，杜绝路径注入</li>
 *   <li>写入前 {@code normalize()} 并校验仍在根目录内，防路径穿越</li>
 *   <li>{@code bizDir} 走白名单</li>
 *   <li>删除只针对本系统 URL 前缀，外链与 preset 一律跳过</li>
 * </ol>
 */
@Slf4j
@Component
public class LocalFileStorage implements FileStorage {

    private static final Set<String> ALLOWED_DIRS = Set.of("avatar");

    private final AppProperties.Upload cfg;
    private final Path baseDir;

    public LocalFileStorage(AppProperties appProperties) {
        this.cfg = appProperties.getUpload();
        this.baseDir = Paths.get(cfg.getDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(baseDir);
            log.info("[文件存储] 根目录 {}", baseDir);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建上传目录: " + baseDir, e);
        }
    }

    @Override
    public String store(byte[] data, String bizDir, String ext) {
        if (!ALLOWED_DIRS.contains(bizDir)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不支持的上传目录");
        }
        if (data == null || data.length == 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "文件内容为空");
        }
        if (data.length > cfg.getMaxSizeBytes()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "图片不能超过 " + (cfg.getMaxSizeBytes() / 1024 / 1024) + "MB");
        }
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = baseDir.resolve(bizDir).normalize();
        Path target = dir.resolve(name).normalize();
        if (!target.startsWith(baseDir)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的文件路径");
        }
        try {
            Files.createDirectories(dir);
            Files.write(target, data);
        } catch (IOException e) {
            log.error("[文件存储] 写入失败 {}", target, e);
            throw new BizException(ErrorCode.SYSTEM_ERROR, "文件保存失败");
        }
        return cfg.getUrlPrefix() + "/" + bizDir + "/" + name;
    }

    @Override
    public void deleteQuietly(String url) {
        if (!isManaged(url)) {
            return;
        }
        String relative = url.substring(cfg.getUrlPrefix().length()).replaceFirst("^/", "");
        Path target = baseDir.resolve(relative).normalize();
        if (!target.startsWith(baseDir)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("[文件存储] 删除失败 {}", url);
        }
    }

    @Override
    public boolean isManaged(String url) {
        return url != null && url.startsWith(cfg.getUrlPrefix() + "/");
    }
}
