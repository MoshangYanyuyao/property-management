package com.community.property.config;

import com.community.property.entity.SysOperationLog;
import com.community.property.mapper.SysOperationLogMapper;
import com.community.property.security.LoginUser;
import com.community.property.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 写操作审计：记录操作人、角色、请求方法、地址、参数摘要、结果、IP、traceId
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final SysOperationLogMapper operationLogMapper;
    private final ObjectMapper objectMapper;

    @Around("execution(* com.community.property.controller..*.*(..))")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return point.proceed();
        }
        HttpServletRequest request = attributes.getRequest();
        if ("GET".equalsIgnoreCase(request.getMethod()) || isSkip(request.getRequestURI())) {
            return point.proceed();
        }
        long start = System.currentTimeMillis();
        boolean success = true;
        String error = null;
        try {
            return point.proceed();
        } catch (Throwable throwable) {
            success = false;
            error = throwable.getMessage();
            throw throwable;
        } finally {
            try {
                save(request, point, success, error, System.currentTimeMillis() - start);
            } catch (Exception ex) {
                log.warn("写入操作日志失败: {}", ex.getMessage());
            }
        }
    }

    private boolean isSkip(String uri) {
        return uri.startsWith("/api/payments/mock-callback") || uri.endsWith("/export");
    }

    private void save(HttpServletRequest request, ProceedingJoinPoint point, boolean success, String error, long cost) {
        LoginUser loginUser = SecurityUtils.currentUserOrNull();
        SysOperationLog entity = new SysOperationLog();
        entity.setUserId(loginUser == null ? null : loginUser.getId());
        entity.setUsername(loginUser == null ? "匿名" : loginUser.getUsername());
        entity.setRoleName(loginUser == null ? "" : String.join(",", loginUser.getRoles()));
        entity.setHttpMethod(request.getMethod());
        entity.setUri(request.getRequestURI());
        entity.setOperationType(operationType(point));
        entity.setParamDigest(buildParamDigest(point));
        entity.setResult(success ? "SUCCESS" : "FAIL");
        entity.setErrorMsg(error == null ? null : truncate(error, 900));
        entity.setIp(clientIp(request));
        entity.setTraceId(MDC.get("traceId"));
        entity.setCostMs(cost);
        entity.setCreatedAt(LocalDateTime.now());
        operationLogMapper.insert(entity);
    }

    private String operationType(ProceedingJoinPoint point) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        String methodName = signature.getMethod().getName();
        String className = signature.getDeclaringType().getSimpleName().replace("Controller", "");
        return className + "." + methodName;
    }

    private String buildParamDigest(ProceedingJoinPoint point) {
        try {
            String json = Arrays.stream(point.getArgs())
                    .filter(arg -> !(arg instanceof HttpServletRequest) && !(arg instanceof jakarta.servlet.http.HttpServletResponse)
                            && !(arg instanceof org.springframework.web.multipart.MultipartFile))
                    .map(this::toJson)
                    .collect(Collectors.joining(", "));
            json = json.replaceAll("(\"password\"\\s*:\\s*)\"[^\"]*\"", "$1\"******\"");
            return truncate(json, 900);
        } catch (Exception ex) {
            return "参数解析失败";
        }
    }

    private String toJson(Object arg) {
        try {
            return objectMapper.writeValueAsString(arg);
        } catch (Exception ex) {
            return String.valueOf(arg);
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        return realIp == null ? request.getRemoteAddr() : realIp;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
