package com.fixflow.customer.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data;
@Data @TableName("customer_address") public class CustomerAddress {
 @TableId(type=IdType.AUTO) private Long id; private Long accountId; private String postcode; private String zoneCode; private String line; private String contactName; private String contactPhone;
}
