package com.hfh.api.modules.question.bo;

import lombok.Data;

import java.util.List;

/**
 * 判题汇总结果
 */
@Data
public class JudgeResult {

    private String status;

    private Integer passedCount;

    private Integer totalCount;

    private List<TestCaseResult> caseResults;

    private String errorMessage;
}
