package com.hfh.api.modules.question.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 运行/提交代码请求
 */
@Data
public class RunCodeRequest {

    @NotBlank(message = "请选择编程语言")
    private String language;

    @NotBlank(message = "请输入代码")
    private String code;
}
