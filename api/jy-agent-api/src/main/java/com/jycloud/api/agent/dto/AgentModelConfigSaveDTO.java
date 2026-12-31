package com.jycloud.api.agent.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 模型接入配置保存请求。
 *
 * <p>新增时 API Key 必填；修改时传空表示保持原凭证不变。
 */
@Data
@Schema(description = "模型接入配置保存请求")
public class AgentModelConfigSaveDTO {

    @NotBlank(message = "配置编码不能为空")
    @Size(max = 64, message = "配置编码不能超过64个字符")
    @Pattern(regexp = "^[a-z][a-z0-9_-]*$", message = "配置编码只允许小写字母、数字、下划线和连字符")
    @Schema(description = "租户内稳定编码")
    private String configCode;

    @NotBlank(message = "配置名称不能为空")
    @Size(max = 128, message = "配置名称不能超过128个字符")
    @Schema(description = "配置名称")
    private String configName;

    @Size(max = 512, message = "配置说明不能超过512个字符")
    @Schema(description = "配置说明")
    private String description;

    @NotNull(message = "接入协议不能为空")
    @Range(min = 1, max = 1, message = "接入协议当前仅支持 1=OpenAI兼容")
    @Schema(description = "接入协议 1=OpenAI兼容")
    private Integer protocol;

    @NotBlank(message = "模型服务地址不能为空")
    @Size(max = 512, message = "模型服务地址不能超过512个字符")
    @Schema(description = "模型服务地址，例如 https://example.com/v1")
    private String baseUrl;

    @ToString.Exclude
    @JSONField(serialize = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Size(max = 2048, message = "API Key不能超过2048个字符")
    @Schema(description = "API Key；新增必填，修改留空表示不修改", format = "password")
    private String apiKey;

    @NotEmpty(message = "允许模型不能为空")
    @Size(max = 50, message = "允许模型不能超过50个")
    @Schema(description = "允许绑定的模型名称列表")
    private List<@NotBlank(message = "模型名称不能为空") @Size(max = 128, message = "模型名称不能超过128个字符") String> allowedModels;

    @Future(message = "凭证到期时间必须晚于当前时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "凭证到期时间，空表示不设置")
    private LocalDateTime credentialExpiresAt;
}
