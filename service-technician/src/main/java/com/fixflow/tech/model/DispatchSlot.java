package com.fixflow.tech.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data; import java.time.LocalDate; import java.time.LocalDateTime;
@Data @TableName("dispatch_slot") public class DispatchSlot { @TableId(type=IdType.AUTO) private Long id; private Long technicianId; private LocalDate workDate; private String timeWindow; private String state; private Long ticketId; private String lockId; private LocalDateTime lockExpiresAt; private Integer version; }
