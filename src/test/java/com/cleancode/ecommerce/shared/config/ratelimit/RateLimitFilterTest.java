package com.cleancode.ecommerce.shared.config.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

class RateLimitFilterTest {
	private final RedisRateLimiter rateLimiter = mock(RedisRateLimiter.class);
	private final RateLimitFilter filter = new RateLimitFilter(
			new RateLimitProperties(true, Map.of(
					"auth-login", new RateLimitProperties.Policy(10, Duration.ofMinutes(1)),
					"public-products", new RateLimitProperties.Policy(60, Duration.ofMinutes(1)))),
			rateLimiter);

	@Test
	void rejectsRequestsWhenLimitIsExceeded() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
		request.setServletPath("/auth/login");
		request.setRemoteAddr("127.0.0.1");
		MockHttpServletResponse response = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);
		when(rateLimiter.tryAcquire(org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any())).thenReturn(30L);

		filter.doFilter(request, response, chain);

		assertEquals(429, response.getStatus());
		assertEquals("30", response.getHeader("Retry-After"));
		assertEquals("{\"status\":429,\"message\":\"Rate limit exceeded\"}", response.getContentAsString());
		verify(chain, never()).doFilter(request, response);
	}

	@Test
	void allowsRequestsUnderTheLimit() throws ServletException, IOException {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public/product/search");
		request.setServletPath("/public/product/search");
		request.setRemoteAddr("127.0.0.1");
		MockHttpServletResponse response = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);
		when(rateLimiter.tryAcquire(org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any())).thenReturn(0L);

		filter.doFilter(request, response, chain);

		verify(chain).doFilter(request, response);
		assertEquals(200, response.getStatus());
	}
}
