package com.hfh.api.modules.question.dto;

import lombok.Data;

/**
 * 题目分页查询参数
 */
@Data
public class QuestionPageQuery {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    private String keyword;

    private Integer difficulty;
}
