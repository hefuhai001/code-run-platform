package com.hfh.api.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.concurrent.TimeUnit;

/**
 * 项目启动后测试 Redis、RabbitMQ、MySQL 连接状态
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartupConnectionTester implements ApplicationRunner {

    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) {
        log.info("====================================");
        log.info("开始检测基础服务连接状态...");

        testRedis();
        testRabbitMQ();
        testMySQL();

        log.info("基础服务连接检测结束");
        log.info("====================================");
    }

    private void testRedis() {
        try {
            String key = "startup:health:redis";
            String value = "ok";
            redisTemplate.opsForValue().set(key, value, 30, TimeUnit.SECONDS);
            String result = redisTemplate.opsForValue().get(key);
            if (value.equals(result)) {
                log.info("[Redis] 连接正常");
            } else {
                log.warn("[Redis] 连接异常：写入与读取值不一致");
            }
        } catch (Exception e) {
            log.error("[Redis] 连接失败：{}", e.getMessage());
        }
    }

    private void testRabbitMQ() {
        try {
            rabbitTemplate.execute(channel -> {
                channel.exchangeDeclarePassive("amq.direct");
                return null;
            });
            log.info("[RabbitMQ] 连接正常");
        } catch (Exception e) {
            log.error("[RabbitMQ] 连接失败：{}", e.getMessage());
        }
    }

    private void testMySQL() {
        try (Connection connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(5);
            if (valid) {
                log.info("[MySQL] 连接正常");
            } else {
                log.warn("[MySQL] 连接异常：连接无效");
            }
        } catch (Exception e) {
            log.error("[MySQL] 连接失败：{}", e.getMessage());
        }
    }
}
