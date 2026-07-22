package com.hfh.api.config;

import lombok.RequiredArgsConstructor;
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
@Component
@RequiredArgsConstructor
public class StartupConnectionTester implements ApplicationRunner {

    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n");
        sb.append("+----------------------------------------------------------------+\n");
        sb.append(" Service Connection Health Check\n");
        sb.append("+----------------------------------------------------------------+\n");

        sb.append(testRedis());
        sb.append(testRabbitMQ());
        sb.append(testMySQL());

        sb.append("+----------------------------------------------------------------+\n");

        System.out.print(sb);
    }

    private String testRedis() {
        try {
            String key = "startup:health:redis";
            String value = "ok";
            redisTemplate.opsForValue().set(key, value, 30, TimeUnit.SECONDS);
            String result = redisTemplate.opsForValue().get(key);
            if (value.equals(result)) {
                return " Redis:       OK     (read/write test passed)\n";
            } else {
                return " Redis:       WARN   (read/write value mismatch)\n";
            }
        } catch (Exception e) {
            return " Redis:       FAIL   (" + e.getMessage() + ")\n";
        }
    }

    private String testRabbitMQ() {
        try {
            rabbitTemplate.execute(channel -> {
                channel.exchangeDeclarePassive("amq.direct");
                return null;
            });
            return " RabbitMQ:    OK     (exchange declare test passed)\n";
        } catch (Exception e) {
            return " RabbitMQ:    FAIL   (" + e.getMessage() + ")\n";
        }
    }

    private String testMySQL() {
        try (Connection connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(5);
            if (valid) {
                return " MySQL:       OK     (connection is valid)\n";
            } else {
                return " MySQL:       WARN   (connection is invalid)\n";
            }
        } catch (Exception e) {
            return " MySQL:       FAIL   (" + e.getMessage() + ")\n";
        }
    }
}
