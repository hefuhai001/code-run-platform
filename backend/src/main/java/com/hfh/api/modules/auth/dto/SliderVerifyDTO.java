package com.hfh.api.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 滑块校验请求 DTO
 */
@Data
public class SliderVerifyDTO {

    @NotBlank(message = "验证token不能为空")
    private String token;

    @NotNull(message = "滑块位置不能为空")
    private Integer position;
}
