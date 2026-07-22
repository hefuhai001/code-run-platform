package com.hfh.api.modules.question.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hfh.api.modules.question.bo.JudgeResult;
import com.hfh.api.modules.question.bo.TestCaseResult;
import com.hfh.api.modules.question.entity.Question;
import com.hfh.api.modules.question.entity.QuestionSubmission;
import com.hfh.api.modules.question.entity.QuestionTestCase;
import com.hfh.api.modules.question.mapper.QuestionMapper;
import com.hfh.api.modules.question.mapper.QuestionSubmissionMapper;
import com.hfh.api.modules.question.mapper.QuestionTestCaseMapper;
import com.hfh.api.modules.question.service.QuestionService;
import com.hfh.api.modules.runner.bo.CreateTaskRequest;
import com.hfh.api.modules.runner.entity.TaskEntity;
import com.hfh.api.modules.runner.service.CodeRunService;
import com.hfh.api.modules.runner.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 题目服务实现，仅在 master 模式下启用
 */
@Slf4j
@Service
@Profile("master")
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionMapper questionMapper;
    private final QuestionTestCaseMapper testCaseMapper;
    private final QuestionSubmissionMapper submissionMapper;
    private final CodeRunService codeRunService;
    private final TaskService taskService;

    private static final int POLL_MAX_ATTEMPTS = 30;
    private static final long POLL_INTERVAL_MS = 1000L;
    private static final int CODE_MAX_LENGTH = 65535;

    @Override
    public Page<Question> pageQuestions(Integer pageNum, Integer pageSize, String keyword, Integer difficulty) {
        QueryWrapper<Question> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        if (StringUtils.hasText(keyword)) {
            wrapper.like("title", keyword);
        }
        if (difficulty != null) {
            wrapper.eq("difficulty", difficulty);
        }
        wrapper.orderByDesc("created_at");
        return questionMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public Question getQuestionById(Long id) {
        return questionMapper.selectById(id);
    }

    @Override
    public List<QuestionTestCase> listSampleCases(Long questionId) {
        return testCaseMapper.selectByQuestionId(questionId, 1);
    }

    @Override
    public List<QuestionTestCase> listAllCases(Long questionId) {
        return testCaseMapper.selectByQuestionId(questionId, null);
    }

    @Override
    public JudgeResult runSampleCases(Long questionId, String language, String code) {
        Question question = getQuestionById(questionId);
        if (question == null) {
            throw new IllegalArgumentException("题目不存在");
        }
        validateCode(code);
        List<QuestionTestCase> cases = listSampleCases(questionId);
        return judge(question, language, code, cases, false);
    }

    @Override
    public QuestionSubmission submit(Long userId, Long questionId, String language, String code) {
        Question question = getQuestionById(questionId);
        if (question == null) {
            throw new IllegalArgumentException("题目不存在");
        }
        validateCode(code);

        QuestionSubmission submission = new QuestionSubmission();
        submission.setUserId(userId);
        submission.setQuestionId(questionId);
        submission.setLanguage(language);
        submission.setCode(code);
        submission.setStatus("JUDGING");
        submission.setPassedCount(0);
        submission.setTotalCount(0);
        submissionMapper.insert(submission);

        List<QuestionTestCase> cases = listAllCases(questionId);
        JudgeResult judgeResult = judge(question, language, code, cases, true);

        submission.setStatus(judgeResult.getStatus());
        submission.setPassedCount(judgeResult.getPassedCount());
        submission.setTotalCount(judgeResult.getTotalCount());
        submission.setResult(toJson(judgeResult.getCaseResults()));
        submissionMapper.updateById(submission);

        return submission;
    }

    @Override
    public QuestionSubmission getSubmission(Long id) {
        return submissionMapper.selectById(id);
    }

    @Override
    public List<QuestionSubmission> listUserSubmissions(Long userId, Long questionId) {
        return submissionMapper.selectByUserAndQuestion(userId, questionId);
    }

    private void validateCode(String code) {
        if (!StringUtils.hasText(code)) {
            throw new IllegalArgumentException("代码不能为空");
        }
        if (code.length() > CODE_MAX_LENGTH) {
            throw new IllegalArgumentException("代码长度超过限制");
        }
    }

    private JudgeResult judge(Question question, String language, String code,
                              List<QuestionTestCase> cases, boolean record) {
        JudgeResult result = new JudgeResult();
        List<TestCaseResult> caseResults = new ArrayList<>();
        int passed = 0;

        for (int i = 0; i < cases.size(); i++) {
            QuestionTestCase tc = cases.get(i);
            TestCaseResult tcResult = executeCase(question, language, code, tc, i + 1);
            caseResults.add(tcResult);
            if ("ACCEPTED".equals(tcResult.getStatus())) {
                passed++;
            }
        }

        String finalStatus = resolveFinalStatus(caseResults);
        result.setStatus(finalStatus);
        result.setPassedCount(passed);
        result.setTotalCount(cases.size());
        result.setCaseResults(caseResults);
        return result;
    }

    private TestCaseResult executeCase(Question question, String language, String code,
                                       QuestionTestCase tc, int index) {
        TestCaseResult result = new TestCaseResult();
        result.setIndex(index);
        result.setExpectedOutput(tc.getExpectedOutput());

        long start = System.currentTimeMillis();
        try {
            CreateTaskRequest req = new CreateTaskRequest();
            req.setLanguage(language);
            req.setCode(code);
            req.setArgs(parseArgs(tc.getInput()));

            cn.dev33.satoken.util.SaResult createRes = codeRunService.createAndExecuteTask(req);
            Map<String, Object> data = (Map<String, Object>) createRes.getData();
            if (data == null || !Boolean.TRUE.equals(data.get("success"))) {
                result.setStatus("SYSTEM_ERROR");
                result.setErrorMessage(createRes.getMsg());
                return result;
            }
            String exeName = (String) data.get("exeName");
            TaskEntity task = pollTaskResult(exeName, question.getTimeLimit());
            long timeUsed = System.currentTimeMillis() - start;
            result.setTimeUsed(timeUsed);

            if (task == null) {
                result.setStatus("TIME_LIMIT_EXCEEDED");
                result.setErrorMessage("判题超时");
                return result;
            }

            String taskStatus = String.valueOf(task.getStatus());
            if (!"COMPLETED".equalsIgnoreCase(taskStatus)) {
                result.setStatus(mapTaskStatus(taskStatus));
                result.setActualOutput(task.getResult());
                result.setErrorMessage(task.getResult());
                return result;
            }

            String actualOutput = task.getResult();
            result.setActualOutput(actualOutput);
            if (compareOutput(actualOutput, tc.getExpectedOutput())) {
                result.setStatus("ACCEPTED");
            } else {
                result.setStatus("WRONG_ANSWER");
            }
        } catch (Exception e) {
            log.error("判题执行异常: questionId={}, index={}", question.getId(), index, e);
            result.setStatus("SYSTEM_ERROR");
            result.setErrorMessage(e.getMessage());
        }
        return result;
    }

    private TaskEntity pollTaskResult(String exeName, Integer timeLimit) throws InterruptedException {
        long deadline = System.currentTimeMillis() + (timeLimit != null ? timeLimit : 1000) + 5000L;
        while (System.currentTimeMillis() < deadline) {
            TaskEntity task = taskService.getOne(new QueryWrapper<TaskEntity>().eq("exe_name", exeName));
            if (task == null) {
                return null;
            }
            String status = task.getStatus();
            if ("COMPLETED".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status)) {
                return task;
            }
            Thread.sleep(POLL_INTERVAL_MS);
        }
        return null;
    }

    private boolean compareOutput(String actual, String expected) {
        if (actual == null) {
            return expected == null;
        }
        return normalize(actual).equals(normalize(expected));
    }

    private String normalize(String output) {
        if (output == null) {
            return "";
        }
        return output.trim().replace("\r\n", "\n").replace("\r", "\n");
    }

    private String mapTaskStatus(String status) {
        if (status == null) {
            return "SYSTEM_ERROR";
        }
        return switch (status.toUpperCase()) {
            case "FAILED" -> "RUNTIME_ERROR";
            case "TIMEOUT" -> "TIME_LIMIT_EXCEEDED";
            default -> "SYSTEM_ERROR";
        };
    }

    private String resolveFinalStatus(List<TestCaseResult> results) {
        if (results.isEmpty()) {
            return "ACCEPTED";
        }
        for (TestCaseResult r : results) {
            if (!"ACCEPTED".equals(r.getStatus())) {
                return r.getStatus();
            }
        }
        return "ACCEPTED";
    }

    private String toJson(Object obj) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(obj);
        } catch (Exception e) {
            return null;
        }
    }

    private List<String> parseArgs(String input) {
        if (!StringUtils.hasText(input)) {
            return List.of();
        }
        List<String> args = new ArrayList<>();
        for (String token : input.split("[\\s\\r\\n]+")) {
            if (!token.isEmpty()) {
                args.add(token);
            }
        }
        return args.isEmpty() ? List.of() : args;
    }
}
