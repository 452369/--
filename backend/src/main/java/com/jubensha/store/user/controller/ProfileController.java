package com.jubensha.store.user.controller;

import com.jubensha.store.common.annotation.CurrentUser;
import com.jubensha.store.common.result.Result;
import com.jubensha.store.common.security.LoginUser;
import com.jubensha.store.user.dto.ProfileUpdateDTO;
import com.jubensha.store.user.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 个人资料（自助）。
 *
 * <p><b>安全设计</b>：两个接口都不加 {@code @PreAuthorize}，也<b>不接受路径 / 请求体里的 userId</b>，
 * 操作对象只能是 JWT 里的当前用户。这样即使拿到 token 也无法修改他人资料。</p>
 */
@Tag(name = "个人资料", description = "修改昵称、性别、签名、手机号与头像")
@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @Operation(summary = "更新个人资料", description = "字段为空表示不修改")
    @PutMapping
    public Result<Void> update(@Valid @RequestBody ProfileUpdateDTO dto, @CurrentUser LoginUser loginUser) {
        profileService.update(loginUser.getUserId(), dto);
        return Result.success("保存成功", null);
    }

    @Operation(summary = "上传头像", description = "multipart/form-data，字段名 file；仅支持 jpg/png/gif/webp，≤5MB")
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file, @CurrentUser LoginUser loginUser) {
        return Result.success("上传成功", profileService.uploadAvatar(loginUser.getUserId(), file));
    }
}
