package com.fixflow.ticket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.ticket.model.TicketInvoice; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select;
@Mapper public interface TicketInvoiceMapper extends BaseMapper<TicketInvoice> { @Select("SELECT * FROM ticket_invoice WHERE ticket_id=#{ticketId} LIMIT 1") TicketInvoice forTicket(long ticketId); }
