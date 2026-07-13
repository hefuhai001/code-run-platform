package com.hfh.api.modules.runner.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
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

    public WorkerRegistryService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 注册 / 刷新 worker 心跳
     */
    public void heartbeat(String instanceId) {
        String key = WORKER_HEARTBEAT_PREFIX + instanceId;
        redisTemplate.opsForValue().set(key, String.valueOf(System.currentTimeMillis()),
                HEARTBEAT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 查询当前在线 worker 数量
     */
    public long getOnlineWorkerCount() {
        Set<String> keys = redisTemplate.keys(WORKER_HEARTBEAT_PREFIX + "*");
        log.info("扫描 worker 心跳 keys: {}", keys);
        if (keys == null || keys.isEmpty()) {
            return 0;
        }
        long now = System.currentTimeMillis();
        long timeoutMillis = HEARTBEAT_TIMEOUT_SECONDS * 1000;
        long count = 0;
        for (String key : keys) {
            String value = redisTemplate.opsForValue().get(key);
            log.info("worker 心跳 key={}, value={}", key, value);
            if (value != null) {
                try {
                    long lastHeartbeat = Long.parseLong(value);
                    if (now - lastHeartbeat <= timeoutMillis) {
                        count++;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        log.info("当前在线 worker 数量: {}", count);
        return count;
    }

    /**
     * 是否至少有一台 worker 在线
     */
    public boolean hasOnlineWorker() {
        return getOnlineWorkerCount() > 0;
    }
}
