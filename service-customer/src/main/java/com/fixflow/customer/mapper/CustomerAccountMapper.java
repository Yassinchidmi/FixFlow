package com.fixflow.customer.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.customer.model.CustomerAccount; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select; import org.apache.ibatis.annotations.Update;
@Mapper public interface CustomerAccountMapper extends BaseMapper<CustomerAccount> {
 @Select("SELECT * FROM customer_account WHERE id=#{id} FOR UPDATE") CustomerAccount locked(long id);
 @Select("SELECT * FROM customer_account WHERE phone=#{phone}") CustomerAccount byPhone(String phone);
 @Update("UPDATE customer_account SET balance=balance-#{amount}, held_balance=held_balance+#{amount} WHERE id=#{id} AND balance>=#{amount}") int placeHold(long id, java.math.BigDecimal amount);
 @Update("UPDATE customer_account SET balance=balance+#{amount}, held_balance=held_balance-#{amount} WHERE id=#{id} AND held_balance>=#{amount}") int releaseHold(long id, java.math.BigDecimal amount);
 @Update("UPDATE customer_account SET held_balance=held_balance-#{held}, balance=balance+#{refund} WHERE id=#{id} AND held_balance>=#{held}") int captureHold(long id, java.math.BigDecimal held, java.math.BigDecimal refund);
 @Update("UPDATE customer_account SET balance=balance+#{amount} WHERE id=#{id}") int addBalance(long id, java.math.BigDecimal amount);
}
