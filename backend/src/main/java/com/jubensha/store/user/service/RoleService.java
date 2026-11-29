package com.jubensha.store.user.service;

import com.jubensha.store.user.dto.RoleSaveDTO;
import com.jubensha.store.user.vo.PermissionVO;
import com.jubensha.store.user.vo.RoleVO;
import java.util.List;
import java.util.Set;

/**
 * RoleService 服务接口。
 */
public interface RoleService {

    List<RoleVO> list();

    Long save(RoleSaveDTO dto);

    void delete(Long roleId);

    List<PermissionVO> permissionTree();

    Set<Long> userRoleIds(Long userId);
}
