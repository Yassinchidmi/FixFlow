package com.fixflow.customer.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data; import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @TableName("authorisation") public class Authorisation {
 @TableId(type=IdType.AUTO) private Long id; private Long accountId; private Long ticketId; private String type; private BigDecimal amount; private String state; private LocalDateTime createdAt; private String reason;
}
