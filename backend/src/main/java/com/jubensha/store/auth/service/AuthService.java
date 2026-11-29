package com.jubensha.store.auth.service;

import com.jubensha.store.auth.dto.LoginDTO;
import com.jubensha.store.auth.dto.PasswordUpdateDTO;
import com.jubensha.store.auth.dto.RegisterDTO;
import com.jubensha.store.auth.vo.CaptchaVO;
import com.jubensha.store.auth.vo.LoginVO;
import com.jubensha.store.auth.vo.UserInfoVO;

/**
 * AuthService 服务接口。
 */
public interface AuthService {

    LoginVO login(LoginDTO dto);

    CaptchaVO generateCaptcha();

    LoginVO register(RegisterDTO dto);

    UserInfoVO me(Long userId);

    void logout(String token);

    void updatePassword(Long userId, PasswordUpdateDTO dto);
}
