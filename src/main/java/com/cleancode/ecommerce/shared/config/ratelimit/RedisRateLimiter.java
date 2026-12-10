package com.cleancode.ecommerce.shared.config.ratelimit;

import java.time.Duration;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class RedisRateLimiter {
	private static final DefaultRedisScript<Long> CONSUME_REQUEST = new DefaultRedisScript<>("""
			local count = redis.call('INCR', KEYS[1])
			if count == 1 then
				redis.call('EXPIRE', KEYS[1], ARGV[1])
			end
			if count > tonumber(ARGV[2]) then
				return math.max(1, redis.call('TTL', KEYS[1]))
			end
			return 0
			""", Long.class);

	private final StringRedisTemplate redisTemplate;

	public RedisRateLimiter(StringRedisTemplate redisTemplate) {
		this.redisTemplate = redisTemplate;
	}

	public long tryAcquire(String key, RateLimitProperties.Policy policy) {
		Duration window = policy.window();
		if (policy.limit() < 1 || window == null || window.isZero() || window.isNegative()
				|| window.getNano() != 0) {
			throw new IllegalArgumentException("Rate-limit policy must have a positive limit and whole-second window");
		}

		Long retryAfter = redisTemplate.execute(CONSUME_REQUEST, List.of(key),
				Long.toString(window.toSeconds()), Integer.toString(policy.limit()));
		if (retryAfter == null) {
			throw new IllegalStateException("Redis rate limiter returned no result");
		}
		return retryAfter;
	}
}
