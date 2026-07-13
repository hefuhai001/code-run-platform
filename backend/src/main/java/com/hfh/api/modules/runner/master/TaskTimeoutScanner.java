package com.hfh.api.modules.runner.master;

import com.hfh.api.modules.runner.entity.TaskEntity;
import com.hfh.api.modules.runner.service.TaskService;
import com.hfh.api.modules.runner.service.WorkerRegistryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * Master 侧任务状态兜底扫描
 */
@Slf4j
@Component
@Profile("master")
public class TaskTimeoutScanner {

    private static final long CREATED_TIMEOUT_SECONDS = 30;

    private final TaskService taskService;

    public TaskTimeoutScanner(TaskService taskService) {
        this.taskService = taskService;
    }

    @Scheduled(fixedRate = 10000)
    public void scanCreatedTimeout() {
        List<TaskEntity> timeoutTasks = taskService.listTimeoutTasks("CREATED", CREATED_TIMEOUT_SECONDS);
        if (timeoutTasks.isEmpty()) {
            return;
        }
        for (TaskEntity task : timeoutTasks) {
            task.setStatus("NO_WORKER");
            task.setResult("没有 Worker 在线，任务未执行");
            task.setUpdatedAt(new Date(System.currentTimeMillis()));
            taskService.updateById(task);
            log.warn("任务长时间未分派，标记为 NO_WORKER: exeName={}", task.getExeName());
        }
    }
}
