// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import java.util.*;
import java.util.regex.*;

import static java.util.Objects.*;

/**
 * Parses a Dockerfile-style argument list into individual string values.
 * <p>
 * The parser supports the bracketed syntax used by Docker for the exec form
 * of {@code CMD}, {@code ENTRYPOINT}, and {@code RUN}. Such a value is a
 * comma-separated list of double-quoted JSON-like string literals, for
 * example:
 * <pre>{@code
 * ["/bin/sh", "-c", "echo \"hello\""]
 * }</pre>
 * This class intentionally implements only the small subset of JSON syntax
 * that is needed for such argument lists: a top-level array of strings. It
 * does not support nested arrays, objects, numbers, booleans, or {@code null}.
 * <p>
 * If an input value is not enclosed in square brackets, it is returned
 * unchanged as a single-element list. This makes the parser convenient for
 * accepting both Dockerfile forms of a command line:
 * <pre>{@code
 * echo hello
 * ["echo", "hello"]
 * }</pre>
 *
 * <h2>Supported escapes</h2>
 * Inside string literals the following escape sequences are supported:
 * {@code \"}, {@code \\}, {@code \/}, {@code \b}, {@code \f}, {@code \n},
 * {@code \r}, {@code \t}, and {@code \\uXXXX} (four hexadecimal digits).
 */
public final class SmartLines
{
    /**
     * Matches one double-quoted string literal.
     * <p>
     * Group 1 captures the raw text between the surrounding quotes. The
     * body is built from either a non-quote, non-backslash character or a
     * backslash followed by any single character. The inner alternation is
     * non-capturing so that group 1 contains the whole literal body rather
     * than only the last iteration of the repeated group.
     */
    private static final Pattern STRING_LITERAL =
	Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");

    /** Matches a possibly empty run of whitespace characters. */
    private static final Pattern WHITESPACE =
	Pattern.compile("\\s*");

    /** Matches a single comma surrounded by optional whitespace. */
    private static final Pattern COMMA_SEPARATOR =
	Pattern.compile("\\s*,\\s*");

    private SmartLines()
    {
	// This class is a static utility and must not be instantiated.
    }

    /**
     * Parses the given value into a list of strings.
     * <p>
     * If {@code value} does not start with {@code [} and end with {@code ]}
     * (ignoring leading and trailing whitespace), it is returned unchanged
     * as the only element of the result list. Otherwise the text between the
     * brackets is parsed as a comma-separated list of double-quoted string
     * literals.
     *
     * @param value the input value, must not be {@code null}
     * @return an immutable list of parsed strings; empty for {@code []}
     * @throws NullPointerException if {@code value} is {@code null}
     * @throws IllegalArgumentException if the bracketed input is malformed
     */
    public static List<String> parse(String value)
    {
	requireNonNull(value, "value can't be null");

	final String trimmed = value.trim();
	if (trimmed.length() < 2
	    || trimmed.charAt(0) != '['
	    || trimmed.charAt(trimmed.length() - 1) != ']')
	    return List.of(value);

	final String inner = trimmed.substring(1, trimmed.length() - 1);
	final Matcher matcher = STRING_LITERAL.matcher(inner);
	final List<String> result = new ArrayList<>();

	int cursor = 0;
	boolean foundAny = false;
	while (matcher.find())
	{
	    final String between = inner.substring(cursor, matcher.start());
	    if (foundAny)
		requireSeparator(between);
	    else
		requireWhitespace(between);

	    result.add(unescape(matcher.group(1)));
	    cursor = matcher.end();
	    foundAny = true;
	}

	if (!foundAny)
	    requireWhitespace(inner);
	else
	    requireWhitespace(inner.substring(cursor));

	return List.copyOf(result);
    }

    /**
     * Ensures that the given text consists only of whitespace.
     *
     * @param text the text between two parsed tokens, before the first
     *             token, or after the last token
     * @throws IllegalArgumentException if the text contains anything other
     *                                  than whitespace
     */
    private static void requireWhitespace(String text)
    {
	if (!WHITESPACE.matcher(text).matches())
	    throw new IllegalArgumentException(
		"Unexpected characters in bracketed list: '" + text + "'");
    }

    /**
     * Ensures that the given text is exactly one comma surrounded by
     * optional whitespace.
     *
     * @param text the text between two parsed string tokens
     * @throws IllegalArgumentException if the text does not consist of a
     *                                  single comma with optional whitespace
     */
    private static void requireSeparator(String text)
    {
	if (!COMMA_SEPARATOR.matcher(text).matches())
	    throw new IllegalArgumentException(
		"Expected a comma between bracketed list elements, but got: '"
		+ text + "'");
    }

    /**
     * Resolves escape sequences in the raw body of a string literal.
     * <p>
     * The {@code \\uXXXX} form is decoded as a single UTF-16 code unit, which
     * naturally supports characters outside the basic multilingual plane
     * when two adjacent surrogate escapes are used.
     *
     * @param raw the raw string body, without surrounding quotes
     * @return the decoded string
     * @throws IllegalArgumentException if an escape sequence is malformed
     *                                  or uses an unsupported escape character
     */
    private static String unescape(String raw)
    {
	final StringBuilder result = new StringBuilder(raw.length());
	int i = 0;
	while (i < raw.length())
	{
	    final char c = raw.charAt(i);
	    if (c != '\\')
	    {
		result.append(c);
		i++;
		continue;
	    }

	    if (i + 1 >= raw.length())
		throw new IllegalArgumentException(
		    "Dangling backslash in bracketed string literal");

	    final char escape = raw.charAt(i + 1);
	    switch (escape)
	    {
		case '"' -> result.append('"');
		case '\\' -> result.append('\\');
		case '/' -> result.append('/');
		case 'b' -> result.append('\b');
		case 'f' -> result.append('\f');
		case 'n' -> result.append('\n');
		case 'r' -> result.append('\r');
		case 't' -> result.append('\t');
		case 'u' ->
		{
		    if (i + 5 >= raw.length())
			throw new IllegalArgumentException(
			    "Incomplete unicode escape in bracketed string literal");

		    final String hex = raw.substring(i + 2, i + 6);
		    final int codePoint;
		    try
		    {
			codePoint = Integer.parseInt(hex, 16);
		    }
		    catch (NumberFormatException e)
		    {
			throw new IllegalArgumentException(
			    "Invalid unicode escape in bracketed string literal: \\u"
			    + hex, e);
		    }
		    result.append((char) codePoint);
		    i += 6;
		    continue;
		}
		default -> throw new IllegalArgumentException(
		    "Invalid escape sequence in bracketed string literal: \\"
		    + escape);
	    }
	    i += 2;
	}
	return result.toString();
    }
}
