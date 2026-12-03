package com.fixflow.parts.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data; import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @TableName("part_reservation") public class PartReservation { @TableId(type=IdType.AUTO) private Long id; private String partCode; private Long ticketId; private Integer quantity; private String state; private String warehouse; private BigDecimal unitPrice; private LocalDateTime createdAt; @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS) private LocalDateTime confirmedAt; }

