package com.fixflow.parts.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data; import java.math.BigDecimal;
@Data @TableName("part_item") public class PartItem { @TableId(type=IdType.AUTO) private Long id; private String code; private String name; private String category; private BigDecimal basePrice; private Integer availableStock; private Integer reservedCount; private String warehouse; }
