package com.jubensha.store.user.service.impl;

import com.jubensha.store.user.service.ProfileService;
import com.jubensha.store.user.service.UserService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.config.AppProperties;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.file.FileStorage;
import com.jubensha.store.common.file.ImageTypeDetector;
import com.jubensha.store.user.dto.ProfileUpdateDTO;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * 个人资料自助服务：玩家/员工修改自己的昵称、性别、签名、手机号与头像。
 *
 * <p>与 {@code UserService.update} 的区别：这里只更新调用者自己，且使用「只 set 非空字段」的
 * patch 语义，不会像管理端那样把没传的 avatar/remark 覆盖成 null。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final SysUserMapper sysUserMapper;
    private final FileStorage fileStorage;
    private final AppProperties appProperties;

    /** 更新个人资料（字段为 null 表示不改） */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, ProfileUpdateDTO dto) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }

        // 手机号唯一性：只在真的改了才校验
        if (dto.getPhone() != null && !dto.getPhone().equals(user.getPhone())) {
            Long exists = sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getPhone, dto.getPhone())
                    .ne(SysUser::getId, userId));
            if (exists != null && exists > 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "该手机号已被其他账号绑定");
            }
        }

        SysUser patch = new SysUser();
        patch.setId(userId);
        if (dto.getNickname() != null) {
            String nickname = dto.getNickname().trim();
            if (nickname.isEmpty()) {
                throw new BizException(ErrorCode.PARAM_ERROR, "昵称不能为空");
            }
            patch.setNickname(nickname);
        }
        if (dto.getGender() != null) {
            patch.setGender(dto.getGender());
        }
        if (dto.getSignature() != null) {
            patch.setSignature(dto.getSignature().trim());
        }
        if (dto.getAvatar() != null && !dto.getAvatar().equals(user.getAvatar())) {
            // 从上传头像切回预设插画时，把旧的托管文件清掉，避免垃圾文件
            if (fileStorage.isManaged(user.getAvatar())) {
                fileStorage.deleteQuietly(user.getAvatar());
            }
            patch.setAvatar(dto.getAvatar());
        }
        if (dto.getPhone() != null) {
            patch.setPhone(dto.getPhone());
        }

        // MyBatis-Plus 默认字段策略为 NOT_NULL，未赋值字段不会出现在 UPDATE 里
        sysUserMapper.updateById(patch);
    }

    /**
     * 上传头像：校验大小 → 魔数识别 → 解码验尺寸 → 落盘 → 更新库 → 删旧图。
     *
     * @return 头像访问地址
     */
    @Transactional(rollbackFor = Exception.class)
    public String uploadAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择要上传的图片");
        }
        long max = appProperties.getUpload().getMaxSizeBytes();
        if (file.getSize() > max) {
            throw new BizException(ErrorCode.PARAM_ERROR, "图片不能超过 " + (max / 1024 / 1024) + "MB");
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "文件读取失败");
        }

        String ext = ImageTypeDetector.detect(data);
        if (ext == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "仅支持 jpg / png / gif / webp 格式的图片");
        }

        // 解码一次，既验证确实是图片，也拦住超大尺寸（防图片炸弹）
        int limit = appProperties.getUpload().getMaxDimension();
        try (ByteArrayInputStream in = new ByteArrayInputStream(data)) {
            BufferedImage img = ImageIO.read(in);
            if (img == null) {
                throw new BizException(ErrorCode.PARAM_ERROR, "图片解析失败，请更换图片");
            }
            if (img.getWidth() > limit || img.getHeight() > limit) {
                throw new BizException(ErrorCode.PARAM_ERROR, "图片尺寸过大，最长边不超过 " + limit + "px");
            }
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "图片解析失败，请更换图片");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }

        String url = fileStorage.store(data, "avatar", ext);

        SysUser patch = new SysUser();
        patch.setId(userId);
        patch.setAvatar(url);
        sysUserMapper.updateById(patch);

        // 旧头像若是本系统托管的，顺手删掉，避免垃圾文件累积
        fileStorage.deleteQuietly(user.getAvatar());
        log.info("[头像] 用户 {} 更新头像 {}", userId, url);
        return url;
    }
}
