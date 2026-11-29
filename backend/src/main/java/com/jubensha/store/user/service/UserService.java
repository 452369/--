package com.jubensha.store.user.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.user.dto.UserQueryDTO;
import com.jubensha.store.user.dto.UserSaveDTO;
import com.jubensha.store.user.vo.UserVO;
import java.util.List;

/**
 * UserService 服务接口。
 */
public interface UserService {

    PageResult<UserVO> page(UserQueryDTO query);

    UserVO get(Long id);

    void update(Long id, UserSaveDTO dto, boolean isAdmin);

    void updateStatus(Long id, Integer status);

    void assignRoles(Long userId, List<Long> roleIds);

    void resetPassword(Long userId, String newPassword);
}
