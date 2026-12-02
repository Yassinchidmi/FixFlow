package com.fixflow.customer.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("customer_account")
public class CustomerAccount {
    @TableId(type=IdType.AUTO) private Long id;
    private String phone;
    private String passwordHash;
    private String fullName;
    private String role;
    private BigDecimal balance;
    private BigDecimal heldBalance; private Long technicianId;
    private LocalDateTime createdAt;
}

