package com.krikbuzz.live.config;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;
import static org.junit.jupiter.api.Assertions.*;

class WebConfigTest {
    private static final String ORIGINS = "http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173,http://127.0.0.1:5174";

    @Test void preflightAllowsOnlyConfiguredOriginsAndRequiredHeaders() throws Exception {
        var filter = new CorsFilter(new WebConfig().corsConfigurationSource(ORIGINS));
        for (var origin : List.of(ORIGINS.split(","))) {
            var request = new MockHttpServletRequest("OPTIONS", "/api/matches/demo/predictions");
            request.addHeader("Origin", origin);
            request.addHeader("Access-Control-Request-Method", "POST");
            request.addHeader("Access-Control-Request-Headers", "authorization,content-type");
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertEquals(200, response.getStatus());
            assertEquals(origin, response.getHeader("Access-Control-Allow-Origin"));
            assertTrue(response.getHeader("Access-Control-Allow-Headers").toLowerCase().contains("authorization"));
            assertTrue(response.getHeader("Access-Control-Allow-Headers").toLowerCase().contains("content-type"));
        }
        var request = new MockHttpServletRequest("GET", "/api/matches");
        request.addHeader("Origin", "https://untrusted.example");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(403, response.getStatus());
        assertNull(response.getHeader("Access-Control-Allow-Origin"));
        assertThrows(IllegalArgumentException.class, () -> WebConfig.origins("*"));
    }
}
