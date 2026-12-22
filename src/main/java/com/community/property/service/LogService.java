package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.PageResult;
import com.community.property.entity.SysOperationLog;
import com.community.property.mapper.SysOperationLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;

/**
 * 操作日志查询
 */
@Service
@RequiredArgsConstructor
public class LogService {

    private final SysOperationLogMapper operationLogMapper;

    public PageResult<SysOperationLog> page(String username, String uri, String result,
                                            LocalDate start, LocalDate end, long page, long size) {
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<SysOperationLog>()
                .like(StringUtils.hasText(username), SysOperationLog::getUsername, username)
                .like(StringUtils.hasText(uri), SysOperationLog::getUri, uri)
                .eq(StringUtils.hasText(result), SysOperationLog::getResult, result)
                .ge(start != null, SysOperationLog::getCreatedAt, start == null ? null : start.atStartOfDay())
                .le(end != null, SysOperationLog::getCreatedAt, end == null ? null : end.atTime(23, 59, 59))
                .orderByDesc(SysOperationLog::getId);
        Page<SysOperationLog> pageResult = operationLogMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(pageResult);
    }
}
