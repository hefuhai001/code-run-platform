package com.hfh.api;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import static cn.dev33.satoken.SaManager.log;

@EnableAsync
@EnableScheduling
@SpringBootApplication
@MapperScan("com.hfh.api.**.mapper")
public class ApiApplication {

    public static void main(String[] args) {
        ConfigurableEnvironment environment = SpringApplication.run(ApiApplication.class, args).getEnvironment();
        String applicationName = environment.getProperty("spring.application.name");
        String serverPort = environment.getProperty("server.port");
        String[] activeProfiles = environment.getActiveProfiles();
        String mode = activeProfiles.length > 0 ? activeProfiles[0] : "default";

        if ("master".equals(mode)) {
            log.info("""
                    
                    +----------------------------------------------------------------+
                     Application: '{}' [MASTER] is running Success!
                     Local URL:    http://localhost:{}
                     Document:     http://localhost:{}/doc.html
                     Document:     http://localhost:{}/swagger-ui/index.html#/
                     Mode:         Master - Task Dispatch Server
                    +----------------------------------------------------------------+
                    """, applicationName, serverPort, serverPort, serverPort);
        } else if ("worker".equals(mode)) {
            log.info("""
                    
                    +----------------------------------------------------------------+
                     Application: '{}' [WORKER] is running Success!
                     Mode:         Worker - Algorithm Execution Server
                     RabbitMQ:     {}
                    +----------------------------------------------------------------+
                    """, applicationName, environment.getProperty("spring.rabbitmq.host", "localhost"));
        } else {
            log.info("""
                    
                    +----------------------------------------------------------------+
                     Application: '{}' is running Success!
                     Local URL:    http://localhost:{}
                     Document:     http://localhost:{}/doc.html
                     Document:     http://localhost:{}/swagger-ui/index.html#/
                    +----------------------------------------------------------------+
                    """, applicationName, serverPort, serverPort, serverPort);
        }
    }

}
