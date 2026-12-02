package com.fixflow.tech.model;
import com.baomidou.mybatisplus.annotation.IdType; import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableName; import lombok.Data;
@Data @TableName("technician") public class Technician { @TableId(type=IdType.AUTO) private Long id; private String displayName; private String zoneCodes; private String certifications; private Double rating; private Integer dailyCap; }
