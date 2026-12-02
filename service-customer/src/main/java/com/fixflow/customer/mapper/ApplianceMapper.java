package com.fixflow.customer.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.customer.model.RegisteredAppliance; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select; import java.util.List;
@Mapper public interface ApplianceMapper extends BaseMapper<RegisteredAppliance> {
 @Select("SELECT * FROM registered_appliance WHERE account_id=#{accountId} ORDER BY id") List<RegisteredAppliance> forAccount(long accountId);
}
