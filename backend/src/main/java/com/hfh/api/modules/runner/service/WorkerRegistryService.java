package com.hfh.api.modules.runner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hfh.api.modules.runner.dto.WorkerHeartbeatInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Worker 注册与发现服务
 */
@Slf4j
@Service
public class WorkerRegistryService {

    private static final String WORKER_HEARTBEAT_PREFIX = "worker:heartbeat:";
    private static final long HEARTBEAT_TIMEOUT_SECONDS = 10;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public WorkerRegistryService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 注册 / 刷新 worker 心跳
     */
    public void heartbeat(WorkerHeartbeatInfo info) {
        String key = WORKER_HEARTBEAT_PREFIX + info.getInstanceId();
        try {
            String value = objectMapper.writeValueAsString(info);
            redisTemplate.opsForValue().set(key, value, HEARTBEAT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("序列化 worker 心跳失败: {}", info, e);
        }
    }

    /**
     * 查询当前在线 worker 列表
     */
    public List<WorkerHeartbeatInfo> getOnlineWorkers() {
        Set<String> keys = redisTemplate.keys(WORKER_HEARTBEAT_PREFIX + "*");
        log.info("扫描 worker 心跳 keys: {}", keys);
        List<WorkerHeartbeatInfo> workers = new ArrayList<>();
        if (keys == null || keys.isEmpty()) {
            return workers;
        }
        long now = System.currentTimeMillis();
        long timeoutMillis = HEARTBEAT_TIMEOUT_SECONDS * 1000;
        for (String key : keys) {
            String value = redisTemplate.opsForValue().get(key);
            log.info("worker 心跳 key={}, value={}", key, value);
            if (value == null) {
                continue;
            }
            try {
                WorkerHeartbeatInfo info = objectMapper.readValue(value, WorkerHeartbeatInfo.class);
                if (now - info.getLastHeartbeat() <= timeoutMillis) {
                    workers.add(info);
                }
            } catch (Exception e) {
                log.warn("解析 worker 心跳失败: {}", value, e);
            }
        }
        log.info("当前在线 worker 数量: {}", workers.size());
        return workers;
    }

    /**
     * 查询当前在线 worker 数量
     */
    public long getOnlineWorkerCount() {
        return getOnlineWorkers().size();
    }

    /**
     * 是否至少有一台 worker 在线
     */
    public boolean hasOnlineWorker() {
        return getOnlineWorkerCount() > 0;
    }
}
