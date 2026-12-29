package com.edgareldy.springsecuritytutorial.aspect;

import java.util.regex.Pattern;
import java.util.Collection;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Logs entry, exit, arguments, and thrown exceptions for every method on
 * every {@code @Service} bean, demonstrating {@code @Around} advice kept
 * entirely outside the business logic it observes.
 * <p>
 * Sensitive values are redacted before logging: a record component named
 * "password"/"token"/"jwt"/"jti"/"secret" (case insensitive), a method
 * argument whose declared parameter name matches the same keywords (e.g.
 * {@code ActivationTokenServiceImpl.validate(String token)}), and the
 * return value of any {@code String}-returning method declared on a class
 * whose simple name contains "Token" (e.g.
 * {@code ActivationTokenServiceImpl.generate(User)}, which hands back a raw
 * token that has no parameter name to key off on the way out).
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    private static final Pattern EMAIL = Pattern.compile("[\\w.%+-]+@[\\w.-]+");

    @Around("execution(* com.edgareldy.springsecuritytutorial.service..*(..))")
    public Object logServiceCall(ProceedingJoinPoint joinPoint) throws Throwable {
        String signature = joinPoint.getSignature().toShortString();
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        String arguments = describeArguments(method, joinPoint.getArgs());
        log.info("Entering {} with arguments [{}]", signature, arguments);
        try {
            Object result = joinPoint.proceed();
            log.info("Exiting {} with result {}", signature, describeResult(method, result));
            return result;
        } catch (Throwable ex) {
            log.error("Exception in {}: {}", signature, maskEmails(ex.getMessage()));
            throw ex;
        }
    }

    private String describeArguments(Method method, Object[] args) {
        Parameter[] parameters = method.getParameters();
        return IntStream.range(0, args.length)
                .mapToObj(i -> isSensitiveName(parameters[i].getName()) ? "***" : describe(args[i]))
                .collect(Collectors.joining(", "));
    }

    private String describeResult(Method method, Object result) {
        if (method.getReturnType() == String.class
                && method.getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT).contains("token")) {
            return "***";
        }
        return describe(result);
    }

    private String describe(Object value) {
        if (value == null) {
            return "null";
        }
        // Recurse into collections, so that records wrapped in a page are masked too.
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(this::describe).collect(Collectors.joining(", ", "[", "]"));
        }
        Class<?> type = value.getClass();
        if (!type.isRecord()) {
            return value.toString();
        }
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName() + "=" + describeComponent(component, value))
                .collect(Collectors.joining(", ", type.getSimpleName() + "[", "]"));
    }

    private Object describeComponent(RecordComponent component, Object record) {
        if (isSensitiveName(component.getName())) {
            return "***";
        }
        try {
            return describe(component.getAccessor().invoke(record));
        } catch (ReflectiveOperationException ex) {
            return "?";
        }
    }

    // Business messages such as "Email x is already in use" carry the address too.
    private String maskEmails(String message) {
        return message == null ? null : EMAIL.matcher(message).replaceAll("***");
    }

    private boolean isSensitiveName(String name) {
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("password") || lower.contains("token") || lower.contains("jwt")
                || lower.contains("jti") || lower.contains("secret")
                || lower.contains("otp")
                // Personal data: logs are kept and shared far more widely than the database.
                || lower.contains("email")
                || lower.endsWith("firstname") || lower.endsWith("lastname");
    }
}
