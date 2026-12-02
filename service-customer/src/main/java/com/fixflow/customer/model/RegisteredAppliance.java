package com.fixflow.customer.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data; import java.time.LocalDate;
@Data @TableName("registered_appliance") public class RegisteredAppliance {
 @TableId(type=IdType.AUTO) private Long id; private Long accountId; private Long addressId; private String category; private String brand; private String model; private String serialNumber; private LocalDate installDate;
}
