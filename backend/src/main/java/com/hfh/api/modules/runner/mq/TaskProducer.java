package com.hfh.api.modules.runner.mq;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@Profile("master")
public class TaskProducer {

    private final RabbitTemplate rabbitTemplate;

    public void sendTask(TaskMessage taskMessage) {
        log.info("发送任务到MQ: exeName={}, language={}", taskMessage.getExeName(), taskMessage.getLanguage());
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.TASK_QUEUE,
                taskMessage
        );
    }
}
