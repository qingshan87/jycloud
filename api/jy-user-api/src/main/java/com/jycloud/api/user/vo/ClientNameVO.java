package com.jycloud.api.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 应用 ID 与展示名称，供远程字段翻译使用。
 */
@Data
@Schema(description = "应用展示信息")
public class ClientNameVO {

    @Schema(description = "应用ID")
    private String clientId;

    @Schema(description = "应用展示名")
    private String clientName;
}
