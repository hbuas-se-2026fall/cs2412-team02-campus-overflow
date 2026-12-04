package com.campusoverflow.identity.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class RedisLoginThrottleTest {

    private static final String USERNAME = "2023001217";
    private static final String KEY = "id:login-fail:" + USERNAME;

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private ValueOperations<String, String> ops;

    private RedisLoginThrottle throttle;

    @BeforeEach
    void setUp() {
        lenient().when(redis.opsForValue()).thenReturn(ops);
        throttle = new RedisLoginThrottle(redis, 5);
    }

    @Test
    void isBlockedOnlyAtThreshold() {
        given(ops.get(KEY)).willReturn(null, "4", "5");
        assertThat(throttle.isBlocked(USERNAME)).isFalse();
        assertThat(throttle.isBlocked(USERNAME)).isFalse();
        assertThat(throttle.isBlocked(USERNAME)).isTrue();
    }

    @Test
    void firstFailureSetsWindowExpiration() {
        given(ops.increment(KEY)).willReturn(1L, 2L);
        throttle.recordFailure(USERNAME);
        throttle.recordFailure(USERNAME);
        then(redis).should(times(1)).expire(eq(KEY), eq(Duration.ofMinutes(1)));
    }

    @Test
    void nullIncrementDoesNotSetExpiration() {
        given(ops.increment(KEY)).willReturn(null);
        throttle.recordFailure(USERNAME);
        then(redis).should(never()).expire(anyString(), any(Duration.class));
    }

    @Test
    void resetDeletesCounter() {
        throttle.reset(USERNAME);
        then(redis).should().delete(KEY);
    }
}
