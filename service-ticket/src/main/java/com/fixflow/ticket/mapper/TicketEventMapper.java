package com.fixflow.ticket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.ticket.model.TicketEvent; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select; import java.util.List;
@Mapper public interface TicketEventMapper extends BaseMapper<TicketEvent> { @Select("SELECT * FROM ticket_event WHERE ticket_id=#{ticketId} ORDER BY created_at,id") List<TicketEvent> forTicket(long ticketId); }
