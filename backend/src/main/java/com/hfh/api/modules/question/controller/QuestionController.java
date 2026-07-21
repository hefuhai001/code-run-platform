package com.hfh.api.modules.question.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.hfh.api.modules.question.bo.JudgeResult;
import com.hfh.api.modules.question.dto.QuestionPageQuery;
import com.hfh.api.modules.question.dto.RunCodeRequest;
import com.hfh.api.modules.question.entity.Question;
import com.hfh.api.modules.question.entity.QuestionSubmission;
import com.hfh.api.modules.question.entity.QuestionTestCase;
import com.hfh.api.modules.question.service.QuestionService;
import com.hfh.api.modules.question.service.QuestionSubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 题目相关接口
 */
@RestController
@RequestMapping("/api/question")
@RequiredArgsConstructor
@Profile("master")
@Tag(name = "题目管理", description = "算法题目、运行、提交判题接口")
public class QuestionController {

    private final QuestionService questionService;
    private final QuestionSubmissionService submissionService;

    @GetMapping("/page")
    @Operation(summary = "分页查询题目列表")
    public SaResult pageQuestions(QuestionPageQuery query) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Question> page =
                questionService.pageQuestions(query.getPageNum(), query.getPageSize(), query.getKeyword(), query.getDifficulty());
        Map<String, Object> data = new HashMap<>();
        data.put("records", page.getRecords());
        data.put("total", page.getTotal());
        data.put("current", page.getCurrent());
        data.put("size", page.getSize());
        return SaResult.data(data);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取题目详情")
    public SaResult getQuestion(@PathVariable Long id) {
        Question question = questionService.getQuestionById(id);
        if (question == null) {
            return SaResult.error("题目不存在");
        }
        List<QuestionTestCase> sampleCases = questionService.listSampleCases(id);
        Map<String, Object> data = new HashMap<>();
        data.put("question", question);
        data.put("sampleCases", sampleCases);
        return SaResult.data(data);
    }

    @PostMapping("/{id}/run")
    @Operation(summary = "运行示例用例")
    public SaResult runCode(@PathVariable Long id, @RequestBody @Valid RunCodeRequest request) {
        JudgeResult result = questionService.runSampleCases(id, request.getLanguage(), request.getCode());
        return SaResult.data(result);
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "提交代码判题")
    public SaResult submitCode(@PathVariable Long id, @RequestBody @Valid RunCodeRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        QuestionSubmission submission = questionService.submit(userId, id, request.getLanguage(), request.getCode());
        return SaResult.data(submission);
    }

    @GetMapping("/submission/{id}")
    @Operation(summary = "获取提交详情")
    public SaResult getSubmission(@PathVariable Long id) {
        QuestionSubmission submission = submissionService.getById(id);
        if (submission == null) {
            return SaResult.error("提交记录不存在");
        }
        return SaResult.data(submission);
    }

    @GetMapping("/{id}/submissions")
    @Operation(summary = "获取当前用户该题目的提交历史")
    public SaResult listSubmissions(@PathVariable Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        List<QuestionSubmission> submissions = submissionService.listByUserAndQuestion(userId, id);
        return SaResult.data(submissions);
    }

    @GetMapping("/submissions")
    @Operation(summary = "获取当前用户所有提交历史")
    public SaResult listAllSubmissions() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<QuestionSubmission> submissions = submissionService.listByUserAndQuestion(userId, null);
        return SaResult.data(submissions);
    }
}
