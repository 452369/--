package com.jubensha.store.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Map;
import com.jubensha.store.common.result.PageQuery;

/**
 * 角色保存入参
 */
@Data
public class RoleSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    @NotBlank(message = "请输入角色编码")
    private String code;
    @NotBlank(message = "请输入角色名称")
    private String name;
    private String description;
    private Integer dataScope;
    private Integer sort;
    private Integer status;
    private List<Long> permissionIds;
}
