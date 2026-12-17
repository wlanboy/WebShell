package com.wlanboy.webshell;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LoginThrottleTest {

	private final MutableClock clock = new MutableClock();
	private final LoginThrottle throttle = new LoginThrottle(clock);

	private void fail(String user, int times) {
		for (int i = 0; i < times; i++) {
			throttle.loginFailed(user);
		}
	}

	@Test
	void locksAfterMaxFailures() {
		fail("user", LoginThrottle.MAX_FAILURES - 1);
		assertThat(throttle.isLocked("user")).isFalse();

		fail("user", 1);
		assertThat(throttle.isLocked("user")).isTrue();
		assertThat(throttle.isLocked("other")).isFalse();
	}

	@Test
	void unlocksAfterLockDurationAndStartsCountingAgain() {
		fail("user", LoginThrottle.MAX_FAILURES);

		clock.advance(LoginThrottle.LOCK_DURATION);
		assertThat(throttle.isLocked("user")).isFalse();

		fail("user", 1);
		assertThat(throttle.isLocked("user")).isFalse();
	}

	@Test
	void successResetsCounter() {
		fail("user", LoginThrottle.MAX_FAILURES - 1);
		throttle.loginSucceeded("user");

		fail("user", LoginThrottle.MAX_FAILURES - 1);
		assertThat(throttle.isLocked("user")).isFalse();
	}

	private static final class MutableClock extends Clock {

		private Instant now = Instant.parse("2026-01-01T00:00:00Z");

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public Instant instant() {
			return now;
		}

		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}
	}
}
