package com.hfh.api.modules.runner.worker;

import com.hfh.api.modules.runner.service.WorkerRegistryService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.util.UUID;

/**
 * Worker 心跳上报组件
 */
@Slf4j
@Component
@Profile("worker")
public class WorkerHeartbeat {

    private final WorkerRegistryService workerRegistryService;

    @Value("${server.port:8080}")
    private int serverPort;

    private String instanceId;

    public WorkerHeartbeat(WorkerRegistryService workerRegistryService) {
        this.workerRegistryService = workerRegistryService;
    }

    @PostConstruct
    public void init() {
        try {
            String host = InetAddress.getLocalHost().getHostName();
            this.instanceId = host + "@" + serverPort + "@" + UUID.randomUUID().toString().substring(0, 8);
        } catch (Exception e) {
            this.instanceId = UUID.randomUUID().toString();
        }
        workerRegistryService.heartbeat(instanceId);
        log.info("Worker 实例注册成功: instanceId={}", instanceId);
    }

    @Scheduled(fixedRate = 5000)
    public void heartbeat() {
        workerRegistryService.heartbeat(instanceId);
        log.debug("Worker 心跳上报: instanceId={}", instanceId);
    }
}
