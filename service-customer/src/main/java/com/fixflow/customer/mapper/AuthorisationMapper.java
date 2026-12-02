package com.fixflow.customer.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.customer.model.Authorisation; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select;
@Mapper public interface AuthorisationMapper extends BaseMapper<Authorisation> {
 @Select("SELECT * FROM authorisation WHERE account_id=#{accountId} AND ticket_id=#{ticketId} AND type=#{type} ORDER BY id DESC LIMIT 1") Authorisation find(long accountId,long ticketId,String type);
}
