package com.fixflow.parts.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.fixflow.parts.model.PartItem; import org.apache.ibatis.annotations.Mapper; import org.apache.ibatis.annotations.Select; import org.apache.ibatis.annotations.Update;
@Mapper public interface PartItemMapper extends BaseMapper<PartItem> {
 @Select("SELECT * FROM part_item WHERE code=#{code} FOR UPDATE") PartItem locked(String code);
 @Select("SELECT * FROM part_item WHERE code=#{code}") PartItem byCode(String code);
 @Update("UPDATE part_item SET available_stock=available_stock-#{quantity},reserved_count=reserved_count+#{quantity} WHERE code=#{code} AND available_stock>=#{quantity}") int reserveStock(String code,int quantity);
 @Update("UPDATE part_item SET available_stock=available_stock+#{quantity},reserved_count=reserved_count-#{quantity} WHERE code=#{code} AND reserved_count>=#{quantity}") int releaseStock(String code,int quantity);
 @Update("UPDATE part_item SET reserved_count=reserved_count-#{quantity} WHERE code=#{code} AND reserved_count>=#{quantity}") int consumeStock(String code,int quantity);
}
