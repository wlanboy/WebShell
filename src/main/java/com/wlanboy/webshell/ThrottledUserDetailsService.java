package com.wlanboy.webshell;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

/**
 * Reports a user as locked while {@link LoginThrottle} blocks the name. Spring Security checks the
 * lock before the password, so a locked account fails even with the right password and costs no
 * BCrypt round.
 */
public class ThrottledUserDetailsService implements UserDetailsService {

	private final InMemoryUserDetailsManager users;
	private final LoginThrottle throttle;

	public ThrottledUserDetailsService(InMemoryUserDetailsManager users, LoginThrottle throttle) {
		this.users = users;
		this.throttle = throttle;
	}

	@Override
	public UserDetails loadUserByUsername(String username) {
		UserDetails user = users.loadUserByUsername(username);
		return User.withUserDetails(user).accountLocked(throttle.isLocked(username)).build();
	}

	@EventListener
	void onFailure(AuthenticationFailureBadCredentialsEvent event) {
		String username = event.getAuthentication().getName();
		// Only known names are counted, so guessing user names cannot fill the map.
		if (users.userExists(username)) {
			throttle.loginFailed(username);
		}
	}

	@EventListener
	void onSuccess(AuthenticationSuccessEvent event) {
		throttle.loginSucceeded(event.getAuthentication().getName());
	}
}
