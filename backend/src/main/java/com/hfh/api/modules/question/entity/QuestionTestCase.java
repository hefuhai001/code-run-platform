package com.hfh.api.modules.question.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 题目测试用例表
 */
@Data
@TableName("question_test_case")
public class QuestionTestCase {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("question_id")
    private Long questionId;

    @TableField("input")
    private String input;

    @TableField("expected_output")
    private String expectedOutput;

    @TableField("is_sample")
    private Integer isSample;

    @TableField("sort_order")
    private Integer sortOrder;
}
