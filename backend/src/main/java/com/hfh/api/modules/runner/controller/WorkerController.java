package com.hfh.api.modules.runner.controller;

import com.hfh.api.modules.runner.bo.CreateTaskRequest;
import com.hfh.api.modules.runner.service.CodeRunService;
import cn.dev33.satoken.util.SaResult;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/worker")
@RequiredArgsConstructor
@Profile("master")
public class WorkerController {

    private final CodeRunService codeRunService;

    /**
     * 创建任务接口
     *
     * @param req 请求参数，包含代码和参数
     * @return 任务创建结果，包含唯一可执行名
     */
    @PostMapping("/create")
    public SaResult createTask(@RequestBody CreateTaskRequest req) {
        return codeRunService.createAndExecuteTask(req);
    }

    /**
     * 查询任务结果接口
     *
     * @param exeName 可执行文件名
     * @return 任务执行结果
     */
    @GetMapping("/result/{exeName}")
    public SaResult getTaskResult(@PathVariable String exeName) {
        return codeRunService.getTaskResult(exeName);
    }
}
