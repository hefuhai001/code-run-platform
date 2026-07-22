package com.hfh.api.modules.question.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hfh.api.base.BaseEntity;
import com.hfh.api.handler.MapStringStringJsonTypeHandler;
import com.hfh.api.handler.StringListTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 题目表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "question", autoResultMap = true)
public class Question extends BaseEntity<Question> {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("title")
    private String title;

    @TableField("difficulty")
    private Integer difficulty;

    @TableField("content")
    private String content;

    @TableField(value = "function_signature", typeHandler = MapStringStringJsonTypeHandler.class)
    private Map<String, String> functionSignature;

    @TableField(value = "supported_languages", typeHandler = StringListTypeHandler.class)
    private List<String> supportedLanguages;

    @TableField("time_limit")
    private Integer timeLimit;

    @TableField("memory_limit")
    private Integer memoryLimit;

    @TableField("status")
    private Integer status;

    @Override
    public Serializable pkVal() {
        return id;
    }
}
