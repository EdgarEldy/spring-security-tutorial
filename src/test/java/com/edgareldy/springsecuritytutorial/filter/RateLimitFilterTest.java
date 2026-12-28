package com.edgareldy.springsecuritytutorial.filter;

import static org.assertj.core.api.Assertions.assertThat;

import com.edgareldy.springsecuritytutorial.config.RateLimitProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests for {@link RateLimitFilter}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
class RateLimitFilterTest {

    private final RateLimitFilter filter = new RateLimitFilter(
            new RateLimitProperties(true, 2, Duration.ofMinutes(1)),
            new ObjectMapper().registerModule(new JavaTimeModule()));

    @Test
    void _01_ShouldReturn429_WhenTheLimitIsExceeded() throws Exception {
        assertThat(call("/api/v1/auth/login")).isEqualTo(200);
        assertThat(call("/api/v1/auth/login")).isEqualTo(200);
        assertThat(call("/api/v1/auth/login")).isEqualTo(429);
    }

    @Test
    void _02_ShouldLetEveryCallThrough_WhenThePathIsNotLimited() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(call("/api/v1/auth/refresh-token")).isEqualTo(200);
        }
    }

    @Test
    void _03_ShouldShareTheLimit_WhenThePathIsPercentEncoded() throws Exception {
        assertThat(call("/api/v1/auth/login")).isEqualTo(200);
        assertThat(call("/api/v1/%61uth/login")).isEqualTo(200);
        assertThat(call("/api/v1/auth/%6Cogin")).isEqualTo(429);
    }

    private int call(String path) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("POST", path), response, new MockFilterChain());
        return response.getStatus();
    }
}
