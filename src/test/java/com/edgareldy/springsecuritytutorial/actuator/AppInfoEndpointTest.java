package com.edgareldy.springsecuritytutorial.actuator;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * Unit tests for {@link AppInfoEndpoint}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
class AppInfoEndpointTest {

    @Test
    void _01_ShouldReportNameAndProfiles_WhenRead() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.application.name", "demo");
        environment.setActiveProfiles("dev");

        AppInfoEndpoint.AppInfo info = new AppInfoEndpoint(environment).appInfo();

        assertThat(info.applicationName()).isEqualTo("demo");
        assertThat(info.activeProfiles()).containsExactly("dev");
        assertThat(info.javaVersion()).isNotBlank();
    }
}
