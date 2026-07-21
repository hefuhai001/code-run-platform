package com.hfh.api.modules.question.bo;

import lombok.Data;

/**
 * 单个测试用例判题结果
 */
@Data
public class TestCaseResult {

    /**
     * 用例序号
     */
    private Integer index;

    /**
     * 状态：ACCEPTED/WRONG_ANSWER/RUNTIME_ERROR/TIME_LIMIT_EXCEEDED/MEMORY_LIMIT_EXCEEDED/COMPILE_ERROR
     */
    private String status;

    /**
     * 实际输出
     */
    private String actualOutput;

    /**
     * 期望输出
     */
    private String expectedOutput;

    /**
     * 执行耗时 ms
     */
    private Long timeUsed;

    /**
     * 错误信息
     */
    private String errorMessage;
}
