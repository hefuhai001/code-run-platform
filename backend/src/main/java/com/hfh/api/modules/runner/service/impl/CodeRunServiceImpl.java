package com.hfh.api.modules.runner.service.impl;

import com.hfh.api.modules.runner.bo.CreateTaskRequest;
import com.hfh.api.modules.runner.core.LanguageConfig;
import com.hfh.api.modules.runner.entity.TaskEntity;
import com.hfh.api.modules.runner.mq.TaskMessage;
import com.hfh.api.modules.runner.mq.TaskProducer;
import com.hfh.api.modules.runner.service.CodeRunService;
import com.hfh.api.modules.runner.service.TaskService;
import com.hfh.api.modules.runner.service.WorkerRegistryService;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Profile("master")
public class CodeRunServiceImpl implements CodeRunService {

    @Autowired
    private TaskProducer taskProducer;

    @Autowired
    private TaskService taskService;

    @Autowired
    private WorkerRegistryService workerRegistryService;

    @Override
    public SaResult createAndExecuteTask(CreateTaskRequest req) {
        String source = req.getCode();
        String language = req.getLanguage() != null ? req.getLanguage() : "c";

        LanguageConfig config = LanguageConfig.fromLanguage(language);
        if (config == null) {
            return SaResult.error("不支持的语言: " + language);
        }

        if (!workerRegistryService.hasOnlineWorker()) {
            return SaResult.error("当前没有 Worker 在线，请稍后重试");
        }

        String baseName = UUID.randomUUID().toString();

        TaskEntity task = new TaskEntity();
        task.setUserId(StpUtil.getLoginIdAsLong());
        task.setExeName(baseName);
        task.setLanguage(language);
        task.setCode(source);
        task.setArgs(req.getArgs());
        task.setStatus("CREATED");
        task.setCreatedAt(new Date(System.currentTimeMillis()));
        task.setUpdatedAt(new Date(System.currentTimeMillis()));

        taskService.save(task);

        TaskMessage message = new TaskMessage();
        message.setExeName(baseName);
        message.setLanguage(language);
        message.setCode(source);
        message.setArgs(req.getArgs());

        taskProducer.sendTask(message);

        Map<String, Object> data = new HashMap<>();
        data.put("success", true);
        data.put("exeName", baseName);
        data.put("language", language);
        data.put("message", "任务创建成功，已分发到Worker执行");
        return SaResult.data(data);
    }

    @Override
    public SaResult getTaskResult(String exeName) {
        TaskEntity task = taskService.getOne(new QueryWrapper<TaskEntity>()
                .eq("exe_name", exeName));

        if (task == null) {
            return SaResult.error("任务不存在");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("success", true);
        data.put("exeName", task.getExeName());
        data.put("language", task.getLanguage());
        data.put("status", task.getStatus());
        data.put("result", task.getResult());
        data.put("createTime", task.getCreatedAt());
        data.put("updateTime", task.getUpdatedAt());
        return SaResult.data(data);
    }

    @Override
    public void executeTaskAsync(TaskEntity task) {
        TaskMessage message = new TaskMessage();
        message.setExeName(task.getExeName());
        message.setLanguage(task.getLanguage());
        message.setCode(task.getCode());
        message.setArgs(task.getArgs());
        taskProducer.sendTask(message);
    }
}
