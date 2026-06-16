package com.it.job_ai_platform.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String role;

    /** 0-禁用 1-启用 */
    private Integer status;

    /** 每日 AI 调用配额 */
    private Integer quotaDaily;

    /** 由 MySQL DEFAULT CURRENT_TIMESTAMP 自动处理 */
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime createdAt;

    /** 由 MySQL ON UPDATE CURRENT_TIMESTAMP 自动处理 */
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime updatedAt;
}
