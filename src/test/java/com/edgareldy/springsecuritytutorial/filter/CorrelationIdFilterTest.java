package com.edgareldy.springsecuritytutorial.filter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests for {@link CorrelationIdFilter}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void _01_ShouldEchoTheHeader_WhenItIsSafe() throws Exception {
        assertThat(correlationIdFor("abc-123")).isEqualTo("abc-123");
    }

    @Test
    void _02_ShouldGenerateAnId_WhenTheHeaderIsMissing() throws Exception {
        assertThat(correlationIdFor(null)).isNotBlank();
    }

    @Test
    void _03_ShouldReplaceTheHeader_WhenItContainsUnsafeCharacters() throws Exception {
        assertThat(correlationIdFor("abc\nFAKE LOG LINE")).doesNotContain("FAKE");
    }

    private String correlationIdFor(String header) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (header != null) {
            request.addHeader(CorrelationIdFilter.HEADER, header);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getHeader(CorrelationIdFilter.HEADER);
    }
}
