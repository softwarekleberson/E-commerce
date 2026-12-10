package com.cleancode.ecommerce.shared.config.ratelimit;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(boolean enabled, Map<String, Policy> policies) {
	public record Policy(int limit, Duration window) {
	}
}
