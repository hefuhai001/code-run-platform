package com.hfh.api.modules.question.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hfh.api.modules.question.entity.Question;
import org.apache.ibatis.annotations.Mapper;

/**
 * 题目表 Mapper
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {
}
