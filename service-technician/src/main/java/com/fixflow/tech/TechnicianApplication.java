package com.fixflow.tech;

import com.fixflow.common.api.ApiExceptionHandler;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.fixflow.tech.mapper")
@EnableScheduling
@Import(ApiExceptionHandler.class)
public class TechnicianApplication {
    public static void main(String[] args) {
        SpringApplication.run(TechnicianApplication.class, args);
    }
}