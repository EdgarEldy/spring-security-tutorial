package com.edgareldy.springsecuritytutorial.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Traces repository calls with the other AOP advice types. Arguments, results
 * and exception messages are never written: they carry personal data.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@Aspect
@Component
public class RepositoryAuditAspect {

    private static final Logger log = LoggerFactory.getLogger(RepositoryAuditAspect.class);

    @Before("execution(* com.edgareldy.springsecuritytutorial.repository..*(..))")
    public void logBefore(JoinPoint joinPoint) {
        log.debug("About to call {}", joinPoint.getSignature().toShortString());
    }

    @AfterReturning("execution(* com.edgareldy.springsecuritytutorial.repository..*(..))")
    public void logAfterReturning(JoinPoint joinPoint) {
        log.debug("Finished calling {}", joinPoint.getSignature().toShortString());
    }

    @AfterThrowing(pointcut = "execution(* com.edgareldy.springsecuritytutorial.repository..*(..))", throwing = "ex")
    public void logAfterThrowing(JoinPoint joinPoint, Exception ex) {
        log.warn("{} threw {}", joinPoint.getSignature().toShortString(), ex.getClass().getSimpleName());
    }
}
