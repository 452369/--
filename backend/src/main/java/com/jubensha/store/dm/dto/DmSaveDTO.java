package com.jubensha.store.dm.dto;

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
 * DM 档案新增/编辑入参
 */
@Data
public class DmSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 新建 DM 时自动创建登录账号 */
    private String username;
    private String password;
    private String phone;
    @NotBlank(message = "请填写 DM 艺名")
    private String stageName;
    private String dmNo;
    private String avatar;
    private Integer gender;
    private String level;
    private List<String> goodGenres;
    private String intro;
    private BigDecimal sessionPrice;
    /** 场间休息间隔（分钟），为空则取系统配置 */
    private Integer restMinutes;
    private String workStatus;
    private LocalDate entryDate;
}
