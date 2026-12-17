package com.wlanboy.webshell;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Locks a user name for {@link #LOCK_DURATION} after {@link #MAX_FAILURES} failed logins in a row.
 * A successful login or the end of the lock resets the counter. Thread-safe.
 */
public class LoginThrottle {

	static final int MAX_FAILURES = 5;
	static final Duration LOCK_DURATION = Duration.ofMinutes(5);

	private record Failures(int count, Instant lockedUntil) {
	}

	private final Clock clock;
	private final Map<String, Failures> failures = new ConcurrentHashMap<>();

	public LoginThrottle(Clock clock) {
		this.clock = clock;
	}

	public boolean isLocked(String username) {
		Failures entry = failures.get(username);
		return entry != null && entry.lockedUntil() != null && clock.instant().isBefore(entry.lockedUntil());
	}

	public void loginFailed(String username) {
		Instant now = clock.instant();
		failures.compute(username, (name, old) -> {
			int count = old == null || lockExpired(old, now) ? 1 : old.count() + 1;
			Instant lockedUntil = count >= MAX_FAILURES ? now.plus(LOCK_DURATION) : null;
			return new Failures(count, lockedUntil);
		});
	}

	public void loginSucceeded(String username) {
		failures.remove(username);
	}

	private static boolean lockExpired(Failures entry, Instant now) {
		return entry.lockedUntil() != null && !now.isBefore(entry.lockedUntil());
	}
}
