package com.jycloud.api.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 用户批量启停请求。
 */
@Data
@Schema(description = "用户批量启停请求")
public class UserBatchStatusDTO {

    @NotEmpty(message = "{required}")
    @Size(max = 100, message = "{noMoreThan}")
    @Schema(description = "用户ID集合，单次最多100条")
    private List<Long> userIds;

    @NotNull(message = "{required}")
    @Min(0)
    @Max(1)
    @Schema(description = "状态：0=停用，1=启用")
    private Integer status;
}
