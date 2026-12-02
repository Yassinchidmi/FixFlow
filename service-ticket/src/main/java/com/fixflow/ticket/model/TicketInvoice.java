package com.fixflow.ticket.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data; import java.math.BigDecimal; import java.time.LocalDate;
@Data @TableName("ticket_invoice") public class TicketInvoice { @TableId(type=IdType.AUTO) private Long id; private Long ticketId; private BigDecimal diagnosticFee; private BigDecimal labour; private BigDecimal parts; private BigDecimal credit; private BigDecimal total; private LocalDate warrantyUntil; }
