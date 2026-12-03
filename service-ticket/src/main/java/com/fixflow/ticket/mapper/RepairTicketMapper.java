package com.fixflow.ticket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.ticket.model.RepairTicket; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select; import org.apache.ibatis.annotations.Update; import java.util.List;
@Mapper public interface RepairTicketMapper extends BaseMapper<RepairTicket> {
 @Select("SELECT * FROM repair_ticket WHERE id=#{id} FOR UPDATE") RepairTicket locked(long id);
 @Select("SELECT * FROM repair_ticket WHERE active_appliance_id=#{applianceId} ORDER BY id DESC LIMIT 1") RepairTicket openForAppliance(long applianceId);
 @Select("SELECT * FROM repair_ticket WHERE idempotency_key=#{key} ORDER BY id DESC LIMIT 1") RepairTicket byIdempotencyKey(String key);
 @Select("SELECT * FROM repair_ticket WHERE state=#{state} ORDER BY created_at DESC") List<RepairTicket> byState(String state);
 @Select("SELECT * FROM repair_ticket WHERE state='DRAFT' AND (created_at < #{cutoff} OR failure_message LIKE 'COMPENSATION_PENDING:%')") List<RepairTicket> staleDrafts(java.time.LocalDateTime cutoff);
 @Update("UPDATE repair_ticket SET active_appliance_id=NULL,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=#{id}") int clearActive(long id);
}
