package com.hfh.api.modules.question.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hfh.api.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 题目提交记录表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_submission")
public class QuestionSubmission extends BaseEntity<QuestionSubmission> {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("question_id")
    private Long questionId;

    @TableField("language")
    private String language;

    @TableField("code")
    private String code;

    @TableField("status")
    private String status;

    @TableField("passed_count")
    private Integer passedCount;

    @TableField("total_count")
    private Integer totalCount;

    @TableField("result")
    private String result;

    @Override
    public Serializable pkVal() {
        return id;
    }
}
