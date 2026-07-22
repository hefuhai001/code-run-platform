package com.hfh.api.modules.runner.worker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hfh.api.modules.runner.dto.WorkerHeartbeatInfo;
import com.hfh.api.modules.runner.service.WorkerRegistryService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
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
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${server.port:8080}")
    private int serverPort;

    private String instanceId;
    private String host;
    private String ip;

    public WorkerHeartbeat(WorkerRegistryService workerRegistryService) {
        this.workerRegistryService = workerRegistryService;
    }

    @PostConstruct
    public void init() {
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            this.host = localHost.getHostName();
            this.ip = localHost.getHostAddress();
        } catch (Exception e) {
            this.host = "unknown";
            this.ip = "127.0.0.1";
        }
        this.instanceId = host + "@" + serverPort + "@" + UUID.randomUUID().toString().substring(0, 8);

        WorkerHeartbeatInfo info = buildHeartbeatInfo();
        workerRegistryService.heartbeat(info);
        log.info("Worker 实例注册成功: {}", toJson(info));
    }

    @Scheduled(fixedRate = 5000)
    public void heartbeat() {
        WorkerHeartbeatInfo info = buildHeartbeatInfo();
        workerRegistryService.heartbeat(info);
        // log.info("Worker 心跳上报: {}", toJson(info));
    }

    private WorkerHeartbeatInfo buildHeartbeatInfo() {
        com.sun.management.OperatingSystemMXBean osBean = (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        double cpuUsage = Math.round(osBean.getProcessCpuLoad() * 10000.0) / 100.0;
        if (cpuUsage < 0) {
            cpuUsage = 0.0;
        }

        long totalMemory = osBean.getTotalMemorySize();
        long freeMemory = osBean.getFreeMemorySize();
        long usedMemory = totalMemory - freeMemory;
        double memoryUsage = Math.round((double) usedMemory / totalMemory * 10000.0) / 100.0;

        return WorkerHeartbeatInfo.builder()
                .instanceId(instanceId)
                .host(host)
                .ip(ip)
                .port(serverPort)
                .cpuUsage(cpuUsage)
                .memoryUsage(memoryUsage)
                .lastHeartbeat(System.currentTimeMillis())
                .build();
    }

    private String toJson(WorkerHeartbeatInfo info) {
        try {
            return objectMapper.writeValueAsString(info);
        } catch (JsonProcessingException e) {
            return info.toString();
        }
    }
}
