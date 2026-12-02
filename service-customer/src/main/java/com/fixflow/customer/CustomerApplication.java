package com.fixflow.customer;

import com.fixflow.common.api.ApiExceptionHandler;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(ApiExceptionHandler.class)
@MapperScan("com.fixflow.customer.mapper")
@org.springframework.scheduling.annotation.EnableScheduling
public class CustomerApplication {
    public static void main(String[] args) { SpringApplication.run(CustomerApplication.class, args); }
}