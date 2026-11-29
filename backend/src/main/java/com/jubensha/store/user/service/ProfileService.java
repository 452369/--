package com.jubensha.store.user.service;

import com.jubensha.store.user.dto.ProfileUpdateDTO;
import org.springframework.web.multipart.MultipartFile;

/**
 * ProfileService 服务接口。
 */
public interface ProfileService {

    void update(Long userId, ProfileUpdateDTO dto);

    String uploadAvatar(Long userId, MultipartFile file);
}
