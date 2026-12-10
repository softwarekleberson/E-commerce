package com.cleancode.ecommerce.shared.config.cors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

class GlobalCorsConfigTest {

	@Test
	void allowsConfiguredOriginWithCredentials() throws Exception {
		var filter = new CorsFilter(
				new GlobalCorsConfig(List.of("https://shop.example.test")).corsConfigurationSource());
		MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/customer/orders");
		request.addHeader("Origin", "https://shop.example.test");
		request.addHeader("Access-Control-Request-Method", "GET");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		assertEquals("https://shop.example.test", response.getHeader("Access-Control-Allow-Origin"));
		assertEquals("true", response.getHeader("Access-Control-Allow-Credentials"));
	}

	@Test
	void rejectsUnconfiguredOrigin() throws Exception {
		var filter = new CorsFilter(
				new GlobalCorsConfig(List.of("https://shop.example.test")).corsConfigurationSource());
		MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/customer/orders");
		request.addHeader("Origin", "https://attacker.example.test");
		request.addHeader("Access-Control-Request-Method", "GET");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		assertEquals(403, response.getStatus());
		assertNull(response.getHeader("Access-Control-Allow-Origin"));
	}
}
