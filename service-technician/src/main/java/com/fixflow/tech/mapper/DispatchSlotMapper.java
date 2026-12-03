package com.fixflow.tech.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.tech.model.DispatchSlot; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select; import org.apache.ibatis.annotations.Update; import java.time.LocalDate; import java.time.LocalDateTime; import java.util.List;
@Mapper public interface DispatchSlotMapper extends BaseMapper<DispatchSlot> {
 @Select("SELECT * FROM dispatch_slot WHERE work_date=#{date} ORDER BY technician_id,time_window") List<DispatchSlot> forDate(LocalDate date);
 @Select("SELECT * FROM dispatch_slot WHERE technician_id=#{technicianId} AND work_date=#{date} AND state='OPEN' ORDER BY time_window") List<DispatchSlot> openFor(long technicianId,LocalDate date);
 @Update("UPDATE dispatch_slot SET state='HELD', lock_id=#{lockId}, ticket_id=#{ticketId}, lock_expires_at=#{expiresAt}, version=version+1 WHERE id=#{slotId} AND state='OPEN'") int lock(long slotId,long ticketId,String lockId,LocalDateTime expiresAt);
 @Update("UPDATE dispatch_slot SET state='BOOKED', lock_expires_at=NULL, version=version+1 WHERE id=#{slotId} AND state='HELD' AND lock_expires_at>CURRENT_TIMESTAMP AND lock_id=#{lockId} AND ticket_id=#{ticketId}") int confirm(long slotId,String lockId,long ticketId);
 @Update("UPDATE dispatch_slot SET state='OPEN', lock_id=NULL, ticket_id=NULL, lock_expires_at=NULL, version=version+1 WHERE id=#{slotId} AND ticket_id=#{ticketId} AND ((state='HELD' AND lock_id=#{lockId}) OR state='BOOKED')") int release(long slotId,String lockId,long ticketId);
 @Update("UPDATE dispatch_slot SET state='OPEN',lock_id=NULL,ticket_id=NULL,lock_expires_at=NULL,version=version+1 WHERE state='HELD' AND lock_expires_at < #{now}") int expire(LocalDateTime now);
 @Update("UPDATE dispatch_slot SET state='OPEN',lock_id=NULL,ticket_id=NULL,lock_expires_at=NULL,version=version+1 WHERE ticket_id=#{ticketId} AND state IN ('HELD','BOOKED')") int releaseTicket(long ticketId);
 @Select("SELECT COUNT(*) FROM dispatch_slot WHERE technician_id=#{technicianId} AND work_date=#{date} AND state IN ('HELD','BOOKED')") int countCommitted(long technicianId,LocalDate date);
}
