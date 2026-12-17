package com.wlanboy.webshell.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CommandLineParserTest {

	@Test
	void splitsOnWhitespace() {
		assertThat(CommandLineParser.parse("  ls \t -la   /tmp ")).containsExactly("ls", "-la", "/tmp");
	}

	@Test
	void emptyLineGivesNoArguments() {
		assertThat(CommandLineParser.parse("   ")).isEmpty();
	}

	@Test
	void singleQuotesKeepEverythingLiterally() {
		assertThat(CommandLineParser.parse("echo 'a  b \\ \"c\"'")).containsExactly("echo", "a  b \\ \"c\"");
	}

	@Test
	void doubleQuotesUnescapeOnlyQuoteAndBackslash() {
		assertThat(CommandLineParser.parse("echo \"a \\\"b\\\" \\\\ \\n\""))
			.containsExactly("echo", "a \"b\" \\ \\n");
	}

	@Test
	void backslashEscapesNextCharacterOutsideQuotes() {
		assertThat(CommandLineParser.parse("echo a\\ b \\'")).containsExactly("echo", "a b", "'");
	}

	@Test
	void adjacentPartsFormOneArgument() {
		assertThat(CommandLineParser.parse("echo pre'mid'\"post\"")).containsExactly("echo", "premidpost");
	}

	@Test
	void emptyQuotesGiveEmptyArgument() {
		assertThat(CommandLineParser.parse("echo '' \"\"")).containsExactly("echo", "", "");
	}

	@Test
	void shellSyntaxIsPassedThroughLiterally() {
		assertThat(CommandLineParser.parse("echo $HOME | wc > out *"))
			.containsExactly("echo", "$HOME", "|", "wc", ">", "out", "*");
	}

	@ParameterizedTest
	@ValueSource(strings = { "echo 'open", "echo \"open", "echo \"open\\\"", "echo trailing\\" })
	void rejectsIncompleteInput(String line) {
		assertThatThrownBy(() -> CommandLineParser.parse(line)).isInstanceOf(InvalidCommandException.class);
	}
}
