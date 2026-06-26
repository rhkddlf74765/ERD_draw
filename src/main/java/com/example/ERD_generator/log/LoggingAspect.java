package com.example.ERD_generator.log;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    @Around(
            "@within(org.springframework.stereotype.Controller) || " +
            "@within(org.springframework.web.bind.annotation.RestController)"
    )
    public Object logControllerLatency(ProceedingJoinPoint joinPoint) throws Throwable {
        String controllerName = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();
        HttpServletRequest request = resolveRequest();
        String httpMethod = request == null ? "-" : request.getMethod();
        String requestUri = request == null ? "-" : request.getRequestURI();

        long startNanos = System.nanoTime();
        log.info("[Request] {} {} -> {}.{}", httpMethod, requestUri, controllerName, methodName);

        try {
            Object result = joinPoint.proceed();
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.info("[Response] {} {} -> {}.{} completed in {} ms",
                    httpMethod, requestUri, controllerName, methodName, elapsedMs);
            return result;
        } catch (Throwable throwable) {
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.error("[Response] {} {} -> {}.{} failed in {} ms: {}",
                    httpMethod,
                    requestUri,
                    controllerName,
                    methodName,
                    elapsedMs,
                    throwable.getClass().getSimpleName());
            throw throwable;
        }
    }

    private HttpServletRequest resolveRequest() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes servletRequestAttributes) {
            return servletRequestAttributes.getRequest();
        }
        return null;
    }
}
