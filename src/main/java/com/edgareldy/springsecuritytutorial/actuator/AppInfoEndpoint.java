package com.edgareldy.springsecuritytutorial.actuator;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Custom actuator endpoint reporting what is running.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@Component
@Endpoint(id = "appinfo")
@RequiredArgsConstructor
public class AppInfoEndpoint {

    private final Environment environment;

    @ReadOperation
    public AppInfo appInfo() {
        return new AppInfo(
                environment.getProperty("spring.application.name"),
                environment.getActiveProfiles(),
                Runtime.version().toString());
    }

    /** What the endpoint returns. */
    public record AppInfo(String applicationName, String[] activeProfiles, String javaVersion) {
    }
}
