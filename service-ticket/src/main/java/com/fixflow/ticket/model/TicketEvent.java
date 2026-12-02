package com.fixflow.ticket.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data; import java.time.LocalDateTime;
@Data @TableName("ticket_event") public class TicketEvent { @TableId(type=IdType.AUTO) private Long id; private Long ticketId; private String fromState; private String toState; private String note; private String actor; private LocalDateTime createdAt; }
