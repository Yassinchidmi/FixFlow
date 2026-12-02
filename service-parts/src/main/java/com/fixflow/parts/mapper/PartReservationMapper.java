package com.fixflow.parts.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.parts.model.PartReservation; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select;
@Mapper public interface PartReservationMapper extends BaseMapper<PartReservation> {
 @Select("SELECT * FROM part_reservation WHERE ticket_id=#{ticketId} AND part_code=#{code} ORDER BY id DESC LIMIT 1") PartReservation forTicket(long ticketId,String code);
}
