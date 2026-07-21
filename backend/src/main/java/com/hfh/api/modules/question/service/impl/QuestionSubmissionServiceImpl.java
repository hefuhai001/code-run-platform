package com.hfh.api.modules.question.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hfh.api.modules.question.entity.QuestionSubmission;
import com.hfh.api.modules.question.mapper.QuestionSubmissionMapper;
import com.hfh.api.modules.question.service.QuestionSubmissionService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 提交记录服务实现，仅在 master 模式下启用
 */
@Service
@Profile("master")
public class QuestionSubmissionServiceImpl extends ServiceImpl<QuestionSubmissionMapper, QuestionSubmission>
        implements QuestionSubmissionService {

    @Override
    public QuestionSubmission getById(Long id) {
        return baseMapper.selectById(id);
    }

    @Override
    public List<QuestionSubmission> listByUserAndQuestion(Long userId, Long questionId) {
        return baseMapper.selectByUserAndQuestion(userId, questionId);
    }
}
