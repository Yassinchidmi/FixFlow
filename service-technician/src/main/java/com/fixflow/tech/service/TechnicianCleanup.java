package com.fixflow.tech.service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; import com.fixflow.tech.mapper.DispatchSlotMapper; import com.fixflow.tech.model.DispatchSlot; import org.springframework.boot.ApplicationRunner; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration; import org.springframework.core.annotation.Order;
@Configuration public class TechnicianCleanup { @Bean @Order(2) ApplicationRunner expireOnBoot(DispatchSlotMapper slots){return args->slots.expire(java.time.LocalDateTime.now());} }
