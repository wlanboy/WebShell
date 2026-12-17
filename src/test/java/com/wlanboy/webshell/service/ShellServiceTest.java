package com.wlanboy.webshell.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import com.wlanboy.webshell.WebshellProperties;

/** Runs real processes, therefore Unix only. */
@EnabledOnOs({ OS.LINUX, OS.MAC })
@Timeout(10)
class ShellServiceTest {

	@TempDir
	Path workdir;

	private ShellService service(Duration timeout, DataSize maxOutput) {
		return new ShellService(new WebshellProperties(workdir, timeout, maxOutput));
	}

	private ShellService service() {
		return service(Duration.ofSeconds(5), DataSize.ofKilobytes(64));
	}

	@Test
	void returnsOutputAndExitCode() throws Exception {
		ShellService.CommandResult result = service().execute("echo 'hello world'");

		assertThat(result.output()).isEqualTo("hello world\n");
		assertThat(result.exitCode()).isZero();
		assertThat(result.successful()).isTrue();
	}

	@Test
	void reportsNonZeroExitCode() throws Exception {
		ShellService.CommandResult result = service().execute("sh -c 'echo failed >&2; exit 3'");

		assertThat(result.exitCode()).isEqualTo(3);
		assertThat(result.output()).isEqualTo("failed\n");
		assertThat(result.successful()).isFalse();
	}

	@Test
	void runsInConfiguredWorkdir() throws Exception {
		ShellService.CommandResult result = service().execute("pwd");

		assertThat(Path.of(result.output().strip()).toRealPath()).isEqualTo(workdir.toRealPath());
	}

	@Test
	void killsCommandAfterTimeout() throws Exception {
		ShellService.CommandResult result = service(Duration.ofMillis(500), DataSize.ofKilobytes(64))
			.execute("sleep 30");

		assertThat(result.timedOut()).isTrue();
		assertThat(result.exitCode()).isEqualTo(ShellService.EXIT_TIMEOUT);
		assertThat(result.successful()).isFalse();
	}

	@Test
	void killsCommandWhenOutputExceedsLimit() throws Exception {
		ShellService.CommandResult result = service(Duration.ofSeconds(5), DataSize.ofBytes(1000)).execute("yes");

		assertThat(result.truncated()).isTrue();
		assertThat(result.timedOut()).isFalse();
		assertThat(result.output()).hasSize(1000);
		assertThat(result.successful()).isFalse();
	}

	@Test
	void stdinIsEmpty() throws Exception {
		long start = System.nanoTime();
		ShellService.CommandResult result = service().execute("cat");

		assertThat(result.exitCode()).isZero();
		assertThat(result.output()).isEmpty();
		assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
	}

	@Test
	void rejectsEmptyCommand() {
		assertThatThrownBy(() -> service().execute("   ")).isInstanceOf(InvalidCommandException.class);
	}

	@Test
	void reportsUnknownProgram() {
		assertThatThrownBy(() -> service().execute("no-such-program-xyz"))
			.isInstanceOf(CommandStartException.class)
			.hasMessageStartingWith("cannot start 'no-such-program-xyz'");
	}
}
