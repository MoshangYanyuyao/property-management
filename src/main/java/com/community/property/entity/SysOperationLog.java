package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_operation_log")
public class SysOperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    private String roleName;

    private String httpMethod;

    private String uri;

    private String operationType;

    private String paramDigest;

    private String result;

    private String errorMsg;

    private String ip;

    private String traceId;

    private Long costMs;

    private LocalDateTime createdAt;
}
