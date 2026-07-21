package com.hfh.api.modules.question.service;

import com.hfh.api.modules.question.bo.JudgeResult;
import com.hfh.api.modules.question.entity.Question;
import com.hfh.api.modules.question.entity.QuestionSubmission;
import com.hfh.api.modules.question.entity.QuestionTestCase;

import java.util.List;

/**
 * 题目服务
 */
public interface QuestionService {

    /**
     * 分页查询上线题目
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<Question> pageQuestions(
            Integer pageNum, Integer pageSize, String keyword, Integer difficulty);

    /**
     * 获取题目详情
     */
    Question getQuestionById(Long id);

    /**
     * 获取题目示例测试用例
     */
    List<QuestionTestCase> listSampleCases(Long questionId);

    /**
     * 获取题目全部测试用例
     */
    List<QuestionTestCase> listAllCases(Long questionId);

    /**
     * 运行示例用例
     */
    JudgeResult runSampleCases(Long questionId, String language, String code);

    /**
     * 提交代码并判题
     */
    QuestionSubmission submit(Long userId, Long questionId, String language, String code);

    /**
     * 获取提交详情
     */
    QuestionSubmission getSubmission(Long id);

    /**
     * 获取用户某题目的提交历史
     */
    List<QuestionSubmission> listUserSubmissions(Long userId, Long questionId);
}
