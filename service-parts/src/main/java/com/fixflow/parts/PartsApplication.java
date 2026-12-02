package com.fixflow.parts;

import com.fixflow.common.api.ApiExceptionHandler;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.fixflow.parts.mapper")
@EnableCaching
@EnableScheduling
@Import(ApiExceptionHandler.class)
public class PartsApplication {
    public static void main(String[] args) {
        SpringApplication.run(PartsApplication.class, args);
    }
}