package com.jubensha.store.community.dto;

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
 * 发布拼车帖入参
 */
@Data
public class CarpoolSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请填写标题") @Size(max = 60, message = "标题最长 60 字")
    private String title;
    @NotBlank(message = "请填写内容") @Size(max = 1000, message = "内容最长 1000 字")
    private String content;
    private Long scriptId;
    private LocalDate playDate;
    private Long timeSlotId;
    @NotNull(message = "请填写还缺几人") @Min(value = 1, message = "至少还缺 1 人") @Max(value = 20, message = "最多 20 人")
    private Integer needPlayers;
    private String contact;
}
