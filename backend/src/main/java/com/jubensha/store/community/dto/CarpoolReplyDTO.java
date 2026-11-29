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
 * 拼车帖回复入参
 */
@Data
public class CarpoolReplyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请输入回复内容") @Size(max = 500, message = "回复最长 500 字")
    private String content;
}
