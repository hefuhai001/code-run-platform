package com.hfh.api.modules.question.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hfh.api.modules.question.entity.QuestionTestCase;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 测试用例表 Mapper
 */
@Mapper
public interface QuestionTestCaseMapper extends BaseMapper<QuestionTestCase> {

    List<QuestionTestCase> selectByQuestionId(@Param("questionId") Long questionId,
                                                   @Param("isSample") Integer isSample);
}
