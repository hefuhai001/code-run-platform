package com.hfh.api.modules.runner.mq;

import com.hfh.api.modules.runner.core.DockerCodeRunner;
import com.hfh.api.modules.runner.entity.TaskEntity;
import com.hfh.api.modules.runner.service.TaskService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Date;

@Slf4j
@Component
@RequiredArgsConstructor
@Profile("worker")
public class TaskConsumer {

    private final DockerCodeRunner codeRunner;

    private final TaskService taskService;

    @RabbitListener(queues = RabbitMQConfig.TASK_QUEUE)
    public void onMessage(TaskMessage message) {
        log.info("Worker收到任务: exeName={}, language={}", message.getExeName(), message.getLanguage());

        TaskEntity task = taskService.getOne(new QueryWrapper<TaskEntity>()
                .eq("exe_name", message.getExeName()));

        if (task == null) {
            log.error("任务不存在: exeName={}", message.getExeName());
            return;
        }

        try {
            task.setStatus("RUNNING");
            task.setUpdatedAt(new Date(System.currentTimeMillis()));
            taskService.updateById(task);

            String language = task.getLanguage() != null ? task.getLanguage() : "c";
            DockerCodeRunner.RunResult result = codeRunner.run(
                    language, task.getExeName(), task.getCode(), task.getArgs());

            if (result.isSuccess()) {
                task.setResult(result.getOutput());
                task.setStatus("COMPLETED");
            } else {
                task.setResult(result.getOutput());
                task.setStatus("FAILED");
            }
        } catch (Exception e) {
            task.setResult("执行异常: " + e.getMessage());
            task.setStatus("FAILED");
        }

        task.setUpdatedAt(new Date(System.currentTimeMillis()));
        taskService.updateById(task);
        log.info("Worker完成任务: exeName={}, status={}", task.getExeName(), task.getStatus());
    }
}
