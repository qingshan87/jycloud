package com.jycloud.api.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 用户批量操作请求。
 */
@Data
@Schema(description = "用户批量操作请求")
public class UserBatchIdsDTO {

    @NotEmpty(message = "{required}")
    @Size(max = 100, message = "{noMoreThan}")
    @Schema(description = "用户ID集合，单次最多100条")
    private List<Long> userIds;
}
