package com.wlanboy.webshell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Web UI: no-cache with an ETag; everything else keeps no-store and gets no ETag. */
@SpringBootTest
@AutoConfigureMockMvc
class StaticResourceTest {

	private static final RequestPostProcessor SHELL_USER = user("user").roles("SHELL");

	@Autowired
	MockMvc mvc;

	@Test
	void staticFilesAreRevalidatedWithEtag() throws Exception {
		// MockMvc does not follow forwards, so "/" can only be checked through /index.html
		for (String path : new String[] { "/index.html", "/login.html", "/style.css", "/shell.js", "/favicon.svg" }) {
			String etag = mvc.perform(get(path).with(SHELL_USER))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-cache"))
				.andExpect(header().doesNotExist("Last-Modified"))
				.andReturn().getResponse().getHeader("ETag");
			assertThat(etag).as(path).startsWith("W/\"");
			mvc.perform(get(path).with(SHELL_USER).header("If-None-Match", etag))
				.andExpect(status().isNotModified());
		}
	}

	@Test
	void loginPageIsRevalidatedWithoutLogin() throws Exception {
		mvc.perform(get("/login.html"))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", "no-cache"))
			.andExpect(header().exists("ETag"));
	}

	@Test
	void apiStaysUncached() throws Exception {
		mvc.perform(get("/settings").with(SHELL_USER))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"))
			.andExpect(header().doesNotExist("ETag"));
	}
}
