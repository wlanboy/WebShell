package com.wlanboy.webshell;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** Uses the passwords from application.yml: user/user and test/test. */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityTest {

	@Autowired
	MockMvc mvc;

	@Test
	void redirectsAnonymousUserToLogin() throws Exception {
		mvc.perform(get("/"))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/login.html"));
	}

	@Test
	void loginPageAndAssetsArePublic() throws Exception {
		for (String path : new String[] { "/login.html", "/style.css", "/csrf.js", "/login.js" }) {
			mvc.perform(get(path)).andExpect(status().isOk());
		}
	}

	@Test
	void faviconIsPublic() throws Exception {
		mvc.perform(get("/favicon.svg"))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith("image/svg+xml"));
		mvc.perform(get("/favicon.ico"))
			.andExpect(status().isMovedPermanently())
			.andExpect(redirectedUrl("/favicon.svg"));
	}

	@Test
	void llmsTxtIsPublicPlainTextUtf8() throws Exception {
		mvc.perform(get("/llms.txt"))
			.andExpect(status().isOk())
			.andExpect(header().string("Content-Type", "text/plain;charset=UTF-8"))
			.andExpect(content().string(startsWith("# WebShell\n")))
			.andExpect(content().string(containsString("POST /execute")));
	}

	@Test
	void probesArePublic() throws Exception {
		mvc.perform(get("/livez")).andExpect(status().isOk());
		mvc.perform(get("/readyz")).andExpect(status().isOk());
	}

	@Test
	void setsContentSecurityPolicy() throws Exception {
		mvc.perform(get("/login.html"))
			.andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")));
	}

	@Test
	void executeWithoutCsrfTokenIsForbidden() throws Exception {
		mvc.perform(post("/execute").with(user("user").roles("SHELL")).param("command", "echo hi"))
			.andExpect(status().isForbidden());
	}

	@Test
	void executeWithoutLoginRedirectsToLogin() throws Exception {
		mvc.perform(post("/execute").with(csrf()).param("command", "echo hi"))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/login.html"));
	}

	@Test
	void executeRunsCommand() throws Exception {
		mvc.perform(post("/execute").with(user("user").roles("SHELL")).with(csrf()).param("command", "echo hi"))
			.andExpect(status().isOk())
			.andExpect(content().string("hi\n"));
	}

	@Test
	void loginWithCorrectPassword() throws Exception {
		mvc.perform(post("/login").with(csrf()).param("username", "user").param("password", "user"))
			.andExpect(redirectedUrl("/"));
	}

	@Test
	void loginWithWrongPassword() throws Exception {
		mvc.perform(post("/login").with(csrf()).param("username", "user").param("password", "wrong"))
			.andExpect(redirectedUrl("/login.html?error"));
	}

	@Test
	void logoutRedirectsToLoginPage() throws Exception {
		mvc.perform(post("/logout").with(user("user").roles("SHELL")).with(csrf()))
			.andExpect(redirectedUrl("/login.html?logout"));
	}

	@Test
	@DirtiesContext
	void locksAccountAfterRepeatedFailures() throws Exception {
		for (int i = 0; i < LoginThrottle.MAX_FAILURES; i++) {
			mvc.perform(post("/login").with(csrf()).param("username", "test").param("password", "wrong"))
				.andExpect(redirectedUrl("/login.html?error"));
		}
		// Locked: even the right password fails now.
		mvc.perform(post("/login").with(csrf()).param("username", "test").param("password", "test"))
			.andExpect(redirectedUrl("/login.html?locked"));
	}
}
