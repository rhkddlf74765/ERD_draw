package com.example.ERD_generator.log;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class ExecutionTimeAspect {

    @Around("@annotation(com.example.ERD_generator.log.MeasureExecutionTime)")
    public Object measureExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long startNanos = System.nanoTime();
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        try {
            Object result = joinPoint.proceed();
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.info("[ExecutionTime] {}.{} completed in {} ms", className, methodName, elapsedMs);
            return result;
        } catch (Throwable throwable) {
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.error("[ExecutionTime] {}.{} failed in {} ms: {}",
                    className,
                    methodName,
                    elapsedMs,
                    throwable.getClass().getSimpleName());
            throw throwable;
        }
    }
}
