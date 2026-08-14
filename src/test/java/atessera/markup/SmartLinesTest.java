// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import java.util.List;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link SmartLines}.
 */
public class SmartLinesTest
{
    // ---- Non-bracketed (plain) input ----

    @Test
    void plainStringReturnsSingleElementList()
    {
	final List<String> result = SmartLines.parse("echo hello");
	assertEquals(List.of("echo hello"), result);
    }

    @Test
    void plainStringWithLeadingTrailingWhitespace()
    {
	final List<String> result = SmartLines.parse("  echo hello  ");
	assertEquals(List.of("  echo hello  "), result);
    }

    @Test
    void emptyPlainString()
    {
	final List<String> result = SmartLines.parse("");
	assertEquals(List.of(""), result);
    }

    // ---- Empty bracketed list ----

    @Test
    void emptyBrackets()
    {
	final List<String> result = SmartLines.parse("[]");
	assertEquals(List.of(), result);
    }

    @Test
    void emptyBracketsWithWhitespace()
    {
	final List<String> result = SmartLines.parse("[  ]");
	assertEquals(List.of(), result);
    }

    // ---- Single element ----

    @Test
    void singleElement()
    {
	final List<String> result = SmartLines.parse("[\"hello\"]");
	assertEquals(List.of("hello"), result);
    }

    @Test
    void singleElementWithWhitespace()
    {
	final List<String> result = SmartLines.parse("[  \"hello\"  ]");
	assertEquals(List.of("hello"), result);
    }

    @Test
    void singleEmptyString()
    {
	final List<String> result = SmartLines.parse("[\"\"]");
	assertEquals(List.of(""), result);
    }

    // ---- Multiple elements ----

    @Test
    void twoElements()
    {
	final List<String> result = SmartLines.parse("[\"hello\", \"world\"]");
	assertEquals(List.of("hello", "world"), result);
    }

    @Test
    void threeElements()
    {
	final List<String> result = SmartLines.parse("[\"a\", \"b\", \"c\"]");
	assertEquals(List.of("a", "b", "c"), result);
    }

    @Test
    void multipleElementsWithExtraWhitespace()
    {
	final List<String> result = SmartLines.parse("[ \"one\" ,  \"two\" , \"three\" ]");
	assertEquals(List.of("one", "two", "three"), result);
    }

    // ---- Escape sequences ----

    @Test
    void escapedDoubleQuote()
    {
	final List<String> result = SmartLines.parse("[\"hello \\\"world\\\"\"]");
	assertEquals(List.of("hello \"world\""), result);
    }

    @Test
    void escapedBackslash()
    {
	final List<String> result = SmartLines.parse("[\"a\\\\b\"]");
	assertEquals(List.of("a\\b"), result);
    }

    @Test
    void escapedForwardSlash()
    {
	final List<String> result = SmartLines.parse("[\"a\\/b\"]");
	assertEquals(List.of("a/b"), result);
    }

    @Test
    void escapedNewline()
    {
	final List<String> result = SmartLines.parse("[\"line1\\nline2\"]");
	assertEquals(List.of("line1\nline2"), result);
    }

    @Test
    void escapedTab()
    {
	final List<String> result = SmartLines.parse("[\"col1\\tcol2\"]");
	assertEquals(List.of("col1\tcol2"), result);
    }

    @Test
    void escapedCarriageReturn()
    {
	final List<String> result = SmartLines.parse("[\"a\\rb\"]");
	assertEquals(List.of("a\rb"), result);
    }

    @Test
    void escapedBackspace()
    {
	final List<String> result = SmartLines.parse("[\"a\\bb\"]");
	assertEquals(List.of("a\bb"), result);
    }

    @Test
    void escapedFormFeed()
    {
	final List<String> result = SmartLines.parse("[\"a\\fb\"]");
	assertEquals(List.of("a\fb"), result);
    }

    @Test
    void unicodeEscape()
    {
	final List<String> result = SmartLines.parse("[\"\\u0041\\u0042\\u0043\"]");
	assertEquals(List.of("ABC"), result);
    }

    @Test
    void unicodeEscapeCyrillic()
    {
	final List<String> result = SmartLines.parse("[\"\\u041f\\u0440\\u0438\\u0432\\u0435\\u0442\"]");
	assertEquals(List.of("Привет"), result);
    }

    @Test
    void multipleEscapesInOneString()
    {
	final List<String> result = SmartLines.parse("[\"a\\tb\\nc\\\\d\\\"e\"]");
	assertEquals(List.of("a\tb\nc\\d\"e"), result);
    }

    // ---- Dockerfile-like examples ----

    @Test
    void dockerCmdStyle()
    {
	final List<String> result = SmartLines.parse("[\"/bin/sh\", \"-c\", \"echo hello\"]");
	assertEquals(List.of("/bin/sh", "-c", "echo hello"), result);
    }

    @Test
    void dockerCmdWithEscapedQuotes()
    {
	final List<String> result = SmartLines.parse(
	    "[\"/bin/sh\", \"-c\", \"echo \\\"hello world\\\"\"]");
	assertEquals(List.of("/bin/sh", "-c", "echo \"hello world\""), result);
    }

    @Test
    void dockerEntrypointStyle()
    {
	final List<String> result = SmartLines.parse("[\"java\", \"-jar\", \"app.jar\"]");
	assertEquals(List.of("java", "-jar", "app.jar"), result);
    }

    // ---- Error cases ----

    @Test
    void bracketAtStartOnlyIsPlain()
    {
	// Starts with '[' but does not end with ']', so it is a plain string
	final List<String> result = SmartLines.parse("[\"hello\"");
	assertEquals(List.of("[\"hello\""), result);
    }

    @Test
    void missingOpeningBracket()
    {
	// This is treated as a plain string, not an error
	final List<String> result = SmartLines.parse("\"hello\"]");
	assertEquals(List.of("\"hello\"]"), result);
    }

    @Test
    void missingCommaBetweenElements()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[\"a\" \"b\"]"));
    }

    @Test
    void extraComma()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[\"a\",, \"b\"]"));
    }

    @Test
    void trailingComma()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[\"a\",]"));
    }

    @Test
    void leadingComma()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[,\"a\"]"));
    }

    @Test
    void unquotedElement()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[hello]"));
    }

    @Test
    void invalidEscapeSequence()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[\"a\\qb\"]"));
    }

    @Test
    void danglingBackslash()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[\"a\\\"]"));
    }

    @Test
    void incompleteUnicodeEscape()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[\"\\u12\"]"));
    }

    @Test
    void invalidUnicodeEscape()
    {
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[\"\\uGGGG\"]"));
    }

    @Test
    void nullInput()
    {
	assertThrows(NullPointerException.class,
		     () -> SmartLines.parse(null));
    }

    // ---- Edge cases ----

    @Test
    void resultIsImmutable()
    {
	final List<String> result = SmartLines.parse("[\"a\", \"b\"]");
	assertThrows(UnsupportedOperationException.class,
		     () -> result.add("c"));
    }

    @Test
    void plainResultIsImmutable()
    {
	final List<String> result = SmartLines.parse("hello");
	assertThrows(UnsupportedOperationException.class,
		     () -> result.add("world"));
    }

    @Test
    void onlyOpenBracketIsPlain()
    {
	// A single '[' is not a bracketed list
	final List<String> result = SmartLines.parse("[");
	assertEquals(List.of("["), result);
    }

    @Test
    void onlyCloseBracketIsPlain()
    {
	final List<String> result = SmartLines.parse("]");
	assertEquals(List.of("]"), result);
    }

    @Test
    void bracketsWithUnquotedText()
    {
	// Text inside brackets that is not a quoted string is an error
	assertThrows(IllegalArgumentException.class,
		     () -> SmartLines.parse("[abc]"));
    }

    @Test
    void manyElements()
    {
	final String[] expected = {"a", "b", "c", "d", "e", "f", "g", "h", "i", "j"};
	final List<String> result = SmartLines.parse(
	    "[\"a\",\"b\",\"c\",\"d\",\"e\",\"f\",\"g\",\"h\",\"i\",\"j\"]");
	assertEquals(List.of(expected), result);
    }
}