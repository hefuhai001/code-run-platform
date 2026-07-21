package com.hfh.api.modules.question.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hfh.api.modules.question.entity.QuestionSubmission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 提交记录表 Mapper
 */
@Mapper
public interface QuestionSubmissionMapper extends BaseMapper<QuestionSubmission> {

    List<QuestionSubmission> selectByUserAndQuestion(@Param("userId") Long userId,
                                                         @Param("questionId") Long questionId);
}
