// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import java.util.*;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class TextStateParserTest
{
    /**
     * A simple model that records every event: header lines parsed, state
     * onLine calls, and state commits.
     */
    static final class RecordingModel
    {
	final List<String> headers = new ArrayList<>();
	final List<String> onLineCalls = new ArrayList<>();
	final List<String> commits = new ArrayList<>();
    }

    /**
     * A HeaderLine that matches lines starting with "Header:".
     * The part after "Header:" is stored in the model.
     */
    static TextStateParser.HeaderLine<RecordingModel> prefixHeader(String prefix)
    {
	return (line, model) ->
	{
	    if (line.startsWith(prefix))
	    {
		model.headers.add(line.substring(prefix.length()));
		return true;
	    }
	    return false;
	};
    }

    /**
     * A NewStateLine that creates a new state when the trimmed line starts
     * with a given marker. The created state records all onLine calls under
     * a specific name.
     */
    static TextStateParser.NewStateLine<RecordingModel> markerState(String marker, String stateName)
    {
	return (line, currentState, model) ->
	{
	    if (line.startsWith(marker))
		return new NamedState(stateName, model);
	    return null;
	};
    }

    /**
     * A state that records every onLine call and adds an entry to model.commits
     * when commit is called.
     */
    static final class NamedState implements TextStateParser.State<RecordingModel>
    {
	final String name;
	final RecordingModel model;

	NamedState(String name, RecordingModel model)
	{
	    this.name = name;
	    this.model = model;
	}

	@Override public void onLine(String line, RecordingModel model)
	{
	    model.onLineCalls.add(name + ":" + line);
	}

	@Override public void commit(RecordingModel model)
	{
	    model.commits.add(name);
	}
    }

    // ---- Constructor tests ----

    @Test public void constructorNullModel()
    {
	final var s = new NamedState("s", new RecordingModel());
	assertThrows(NullPointerException.class, () ->
		     new TextStateParser<>(null, s, List.of(), List.of()));
    }

    @Test public void constructorNullInitialState()
    {
	assertThrows(NullPointerException.class, () ->
	    new TextStateParser<>(new RecordingModel(), null, List.of(), List.of()));
    }

    @Test public void constructorNullLists()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("s", model);
	final var parser = new TextStateParser<>(model, s, null, null);
	assertNotNull(parser);
	// Should not throw — null lists are replaced with empty lists
	parser.parse(List.of("hello"));
	assertEquals(List.of("s:hello"), model.onLineCalls);
	assertEquals(List.of("s"), model.commits);
    }

    // ---- Empty input ----

    @Test public void emptyInput()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, s, List.of(), List.of());
	parser.parse(List.of());
	// commit must be called even with no lines
	assertEquals(List.of("initial"), model.commits);
	assertTrue(model.onLineCalls.isEmpty());
	assertTrue(model.headers.isEmpty());
    }

    // ---- Headers only ----

    @Test public void headersOnly()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, s,
	    List.of(prefixHeader("Title:")),
	    List.of());
	parser.parse(List.of("Title:Hello"));
	// The line is recognised as header, no state onLine call
	assertEquals(List.of("Hello"), model.headers);
	assertTrue(model.onLineCalls.isEmpty());
	assertEquals(List.of("body"), model.commits);
    }

    @Test public void headersOnlyMultiple()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, s,
	    List.of(prefixHeader("A:"), prefixHeader("B:")),
	    List.of());
	parser.parse(List.of("A:alpha", "B:beta"));
	assertEquals(List.of("alpha", "beta"), model.headers);
	assertTrue(model.onLineCalls.isEmpty());
	assertEquals(List.of("body"), model.commits);
    }

    @Test public void emptyLinesBetweenHeaders()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, s,
	    List.of(prefixHeader("Key:")),
	    List.of());
	parser.parse(List.of("Key:first", "", "  ", "Key:second"));
	// Empty and whitespace-only lines are skipped during headers phase
	assertEquals(List.of("first", "second"), model.headers);
	assertTrue(model.onLineCalls.isEmpty());
    }

    // ---- Body only (no headers) ----

    @Test public void initialStateNoHeadersNoTransitions()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, s, List.of(), List.of());
	parser.parse(List.of("line1", "line2", "line3"));
	assertEquals(List.of("initial:line1", "initial:line2", "initial:line3"),
	    model.onLineCalls);
	assertEquals(List.of("initial"), model.commits);
    }

    // ---- State transitions ----

    @Test public void singleStateTransition()
    {
	final var model = new RecordingModel();
	final var initial = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, initial, List.of(),
	    List.of(markerState("## ", "section")));
	parser.parse(List.of("line0", "## section", "line1", "line2"));
	// line0 goes to initial, "## section" triggers transition,
	// line1 and line2 go to section state
	assertEquals(List.of("initial:line0", "section:line1", "section:line2"),
	    model.onLineCalls);
	assertEquals(List.of("initial", "section"), model.commits);
    }

    @Test public void multipleStateTransitions()
    {
	final var model = new RecordingModel();
	final var initial = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, initial, List.of(),
	    List.of(markerState("## ", "section"), markerState("---", "divider")));
	parser.parse(List.of("a", "## one", "b", "---", "c", "## two", "d"));
	assertEquals(List.of(
		"initial:a",
		"section:b",
		"divider:c",
		"section:d"),
	    model.onLineCalls);
	assertEquals(List.of("initial", "section", "divider", "section"), model.commits);
    }

    @Test public void consecutiveTransitionsNoBodyLines()
    {
	final var model = new RecordingModel();
	final var initial = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, initial, List.of(),
	    List.of(markerState("@@ ", "s1"), markerState("++ ", "s2")));
	parser.parse(List.of("@@ first", "++ second"));
	// No body lines at all; each marker line triggers transition
	assertTrue(model.onLineCalls.isEmpty());
	assertEquals(List.of("initial", "s1", "s2"), model.commits);
    }

    @Test public void transitionLineNotDispatchedToState()
    {
	// The line that triggers a transition must NOT be passed to any state's onLine
	final var model = new RecordingModel();
	final var initial = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, initial, List.of(),
	    List.of(markerState("@@ ", "section")));
	parser.parse(List.of("@@ section"));
	assertTrue(model.onLineCalls.isEmpty());
	assertEquals(List.of("initial", "section"), model.commits);
    }

    // ---- Headers followed by body ----

    @Test public void headersThenBody()
    {
	final var model = new RecordingModel();
	final var initial = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, initial,
	    List.of(prefixHeader("Author:")),
	    List.of());
	parser.parse(List.of("Author:John", "", "First paragraph.", "Second paragraph."));
	assertEquals(List.of("John"), model.headers);
	assertEquals(List.of("body:First paragraph.", "body:Second paragraph."),
	    model.onLineCalls);
    }

    @Test public void firstNonHeaderLineIsTheBodyTransition()
    {
	// The line that ends the headers phase is checked for state transition
	final var model = new RecordingModel();
	final var initial = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, initial,
	    List.of(prefixHeader("Title:")),
	    List.of(markerState("@@ ", "section")));
	parser.parse(List.of("Title:Hello", "@@ first section", "content"));
	assertEquals(List.of("Hello"), model.headers);
	// "@@ first section" ended headers AND triggered transition — no onLine for it
	assertEquals(List.of("section:content"), model.onLineCalls);
	assertEquals(List.of("body", "section"), model.commits);
    }

    @Test public void firstNonHeaderLineDoesNotMatchAnyTransition()
    {
	final var model = new RecordingModel();
	final var initial = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, initial,
	    List.of(prefixHeader("Title:")),
	    List.of(markerState("## ", "section")));
	parser.parse(List.of("Title:Hello", "just a line", "another line"));
	assertEquals(List.of("Hello"), model.headers);
	assertEquals(List.of("body:just a line", "body:another line"),
	    model.onLineCalls);
	assertEquals(List.of("body"), model.commits);
    }

    // ---- Whitespace in transitions ----

    @Disabled @Test public void transitionMarkerWithLeadingWhitespace()
    {
	// newStateLines receive a trimmed version of the line
	final var model = new RecordingModel();
	final var initial = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, initial, List.of(),
	    List.of(markerState("## ", "section")));
	parser.parse(List.of("  ## section", "content"));
	assertEquals(List.of("section:content"), model.onLineCalls);
	assertEquals(List.of("initial", "section"), model.commits);
    }

    // ---- No matching transition ----

    @Test public void noMatchingTransitionAllLinesToState()
    {
	final var model = new RecordingModel();
	final var initial = new NamedState("only", model);
	final var parser = new TextStateParser<>(model, initial, List.of(),
	    List.of(markerState("## ", "section")));
	parser.parse(List.of("no marker here", "neither here"));
	assertEquals(List.of("only:no marker here", "only:neither here"),
	    model.onLineCalls);
	assertEquals(List.of("only"), model.commits);
    }

    // ---- Single line input ----

    @Test public void singleLineHeader()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, s,
	    List.of(prefixHeader("X:")),
	    List.of());
	parser.parse(List.of("X:value"));
	assertEquals(List.of("value"), model.headers);
	assertTrue(model.onLineCalls.isEmpty());
	assertEquals(List.of("body"), model.commits);
    }

    @Test public void singleLineBody()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("body", model);
	final var parser = new TextStateParser<>(model, s,
	    List.of(),
	    List.of());
	parser.parse(List.of("single"));
	assertEquals(List.of("body:single"), model.onLineCalls);
	assertEquals(List.of("body"), model.commits);
    }

    // ---- Whitespace-only lines during states phase ----

    @Test public void whitespaceOnlyLinesInStatesPhase()
    {
	// onLine receives the original line, even if it is whitespace-only
	final var model = new RecordingModel();
	final var s = new NamedState("s", model);
	final var parser = new TextStateParser<>(model, s, List.of(), List.of());
	parser.parse(List.of("a", "   ", "b"));
	assertEquals(List.of("s:a", "s:   ", "s:b"), model.onLineCalls);
    }

    // ---- Empty string lines during states phase ----

    @Test public void emptyStringLinesInStatesPhase()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("s", model);
	final var parser = new TextStateParser<>(model, s, List.of(), List.of());
	parser.parse(List.of("a", "", "b"));
	assertEquals(List.of("s:a", "s:", "s:b"), model.onLineCalls);
    }

    // ---- Multiple header matchers with priority ----

    @Test public void headerMatchersFirstMatchWins()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("body", model);
	// Two matchers, both accept the same line "X:value"
	// First in list wins
	final TextStateParser.HeaderLine<RecordingModel> h1 = (line, m) ->
	{
	    if (line.startsWith("X:"))
	    {
		m.headers.add("first:" + line.substring(2));
		return true;
	    }
	    return false;
	};
	final TextStateParser.HeaderLine<RecordingModel> h2 = (line, m) ->
	{
	    if (line.startsWith("X:"))
	    {
		m.headers.add("second:" + line.substring(2));
		return true;
	    }
	    return false;
	};
	final var parser = new TextStateParser<>(model, s, List.of(h1, h2), List.of());
	parser.parse(List.of("X:value"));
	assertEquals(List.of("first:value"), model.headers);
    }

    // ---- State transition priority ----

    @Disabled @Test public void stateTransitionFirstMatchWins()
    {
	final var model = new RecordingModel();
	final var initial = new NamedState("initial", model);
	final var parser = new TextStateParser<>(model, initial, List.of(),
	    List.of(
		markerState("## ", "first"),
		markerState("## ", "second")));
	parser.parse(List.of("## section", "content"));
	assertEquals(List.of("first:content"), model.onLineCalls);
	assertEquals(List.of("initial", "first"), model.commits);
    }

    // ---- Null line elements (defensive) ----

    @Disabled @Test public void listContainsNullLines()
    {
	final var model = new RecordingModel();
	final var s = new NamedState("s", model);
	final var parser = new TextStateParser<>(model, s, List.of(), List.of());
	assertThrows(NullPointerException.class, () ->
	    parser.parse(Arrays.asList("a", null, "b")));
    }
}
