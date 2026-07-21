package com.hfh.api.modules.question.service;

import com.hfh.api.modules.question.entity.QuestionSubmission;

import java.util.List;

/**
 * 提交记录服务
 */
public interface QuestionSubmissionService {

    QuestionSubmission getById(Long id);

    List<QuestionSubmission> listByUserAndQuestion(Long userId, Long questionId);
}
