package com.jubensha.store.auth.dto;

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
 * 修改密码入参
 */
@Data
public class PasswordUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请输入原密码")
    private String oldPassword;
    
    @NotBlank(message = "请输入新密码") @Size(min = 6, max = 32, message = "密码长度需在 6-32 位之间")
    private String newPassword;
}
