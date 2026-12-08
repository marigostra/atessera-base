// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;


import java.util.*;
import atessera.json.*;

public class PresentationParserTest
{
    // Empty input
    @Test public void emptyInput()
    {
	final var pres = PresentationParser.parsePresentation(List.of());
	assertNotNull(pres);
	assertNull(pres.getTitle());
	assertNull(pres.getFrames());
    }

    // Global headers
    @Test public void singleTitleHeader()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "TITLE EN Hello World"
	));
	assertNull(pres.getOutput());
	assertEquals("Hello World", pres.getTitle());
	assertNull(pres.getSubtitle());
	assertNull(pres.getAuthors());
	assertNull(pres.getInstitute());
	assertNull(pres.getDate());
	assertNull(pres.getTheme());
    }

    @Test public void allGlobalHeaders()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
								      "OUTPUT presentation.pdf",
	    "TITLE EN My Presentation",
	    "SUBTITLE A Deep Dive",
	    "AUTHORS Alice, Bob",
	    "INSTITUTE Tomsk State University",
	    "DATE 2025-01-15",
	    "THEME dark"
	));
	assertEquals("presentation.pdf", pres.getOutput());
	assertEquals("My Presentation", pres.getTitle());
	assertEquals("A Deep Dive", pres.getSubtitle());
	assertEquals("Alice, Bob", pres.getAuthors());
	assertEquals("Tomsk State University", pres.getInstitute());
	assertEquals("2025-01-15", pres.getDate());
	assertEquals("dark", pres.getTheme());
    }

    @Test public void globalHeadersWithLeadingWhitespace()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "  TITLE EN Padded",
	    "\tSUBTITLE Also Padded"
	));
	assertEquals("Padded", pres.getTitle());
	assertEquals("Also Padded", pres.getSubtitle());
    }

        @Test public void globalHeadersWithComments()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "# TODO: It's just a test",
	    "  TITLE EN Padded",
	    "\tSUBTITLE Also Padded"
	));
	assertEquals("Padded", pres.getTitle());
	assertEquals("Also Padded", pres.getSubtitle());
    }

    @Test public void globalHeadersWithEmptyLinesBetween()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "TITLE EN First",
	    "",
	    "  ",
	    "SUBTITLE Second"
	));
	assertEquals("First", pres.getTitle());
	assertEquals("Second", pres.getSubtitle());
    }

    @Test public void titleWithoutText()
    {
	// TITLE EN followed by nothing — group 2 captures empty string
	final var pres = PresentationParser.parsePresentation(List.of(
	    "TITLE EN"
	));
	assertNotNull(pres.getTitle());
	assertTrue(pres.getTitle().isEmpty());
    }

    // Single frame, no type specified
    @Test public void singleFrameDefaultType()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "Hello world",
	    "Second line",
	    "FRAME END"
	));
	assertNotNull(pres.getFrames());
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals(PresentationContent.FrameType.MARKDOWN, frame.getType());
	assertNull(frame.getTitle());
	assertNull(frame.getSubtitle());
	assertNull(frame.getLabel());
	assertEquals(List.of("Hello world", "Second line"), frame.getSource());
    }

    // Single frame with explicit type
    @Test public void singleFrameLatexType()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN LATEX",
	    "\\section{Intro}",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	assertEquals(PresentationContent.FrameType.LATEX, pres.getFrames().get(0).getType());
    }

    @Test public void singleFrameCaseInsensitiveType()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN latex",
	    "content",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	assertEquals(PresentationContent.FrameType.LATEX, pres.getFrames().get(0).getType());
    }

    @Test public void singleFrameUnknownTypeDefaultsToMarkdown()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN BOGUS_TYPE",
	    "content",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	assertEquals(PresentationContent.FrameType.MARKDOWN, pres.getFrames().get(0).getType());
    }

    // Frame metadata
    @Test public void frameWithAllMetadata()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN MARKDOWN",
	    "TITLE My Slide",
	    "SUBTITLE A Subtitle",
	    "LABEL my-slide",
	    "LISTING_LANG java",
	    "Source line 1",
	    "Source line 2",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals("My Slide", frame.getTitle());
	assertEquals("A Subtitle", frame.getSubtitle());
	assertEquals("my-slide", frame.getLabel());
	assertEquals("java", frame.getListingLang());
	assertEquals(List.of("Source line 1", "Source line 2"), frame.getSource());
    }

    @Test public void frameMetadataEmptyLinesBeforeMetadata()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "",
	    "  ",
	    "TITLE After Blank",
	    "source",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals("After Blank", frame.getTitle());
	assertEquals(List.of("source"), frame.getSource());
    }

    @Test public void frameMetadataEmptyLineAfterMetadataStartsSource()
    {
	// An empty line after metadata switches to source mode
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "TITLE My Title",
	    "",
	    "source line",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals("My Title", frame.getTitle());
	assertEquals(List.of("", "source line"), frame.getSource());
    }

    @Test public void frameMetadataNonMetadataLineStartsSource()
    {
	// A non-metadata, non-empty line switches to source; that line is included
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "TITLE My Title",
	    "first source line",
	    "second source line",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals("My Title", frame.getTitle());
	assertEquals(List.of("first source line", "second source line"), frame.getSource());
    }

    @Test public void frameNoMetadataAtAll()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "just content",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertNull(frame.getTitle());
	assertEquals(List.of("just content"), frame.getSource());
    }

    // ---- Multiple frames ----

    @Test public void multipleFrames()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN MARKDOWN",
	    "TITLE First",
	    "md content",
	    "FRAME END",
	    "",
	    "FRAME BEGIN LATEX",
	    "TITLE Second",
	    "\\latex",
	    "FRAME END"
	));
	assertEquals(2, pres.getFrames().size());

	final var f1 = pres.getFrames().get(0);
	assertEquals(PresentationContent.FrameType.MARKDOWN, f1.getType());
	assertEquals("First", f1.getTitle());
	assertEquals(List.of("md content"), f1.getSource());

	final var f2 = pres.getFrames().get(1);
	assertEquals(PresentationContent.FrameType.LATEX, f2.getType());
	assertEquals("Second", f2.getTitle());
	assertEquals(List.of("\\latex"), f2.getSource());
    }

    @Test public void multipleFramesNoGap()
    {
	// FRAME END immediately followed by FRAME BEGIN
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "first content",
	    "FRAME END",
	    "FRAME BEGIN",
	    "second content",
	    "FRAME END"
	));
	assertEquals(2, pres.getFrames().size());
	assertEquals(List.of("first content"), pres.getFrames().get(0).getSource());
	assertEquals(List.of("second content"), pres.getFrames().get(1).getSource());
    }

    // ---- Headers and frames together ----

    @Test public void headersAndFrame()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "TITLE EN My Pres",
	    "AUTHORS Me",
	    "INSTITUTE Tomsk State University",
	    "",
	    "FRAME BEGIN MARKDOWN",
	    "TITLE Slide One",
	    "# Heading",
	    "Body text",
	    "FRAME END"
	));
	assertEquals("My Pres", pres.getTitle());
	assertEquals("Me", pres.getAuthors());
	assertEquals("Tomsk State University", pres.getInstitute());
	assertEquals(1, pres.getFrames().size());
	assertEquals("Slide One", pres.getFrames().get(0).getTitle());
	assertEquals(List.of("# Heading", "Body text"), pres.getFrames().get(0).getSource());
    }

    // ---- Frame with empty source ----

    @Test public void frameWithEmptySource()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN LATEX",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals(PresentationContent.FrameType.LATEX, frame.getType());
	assertTrue(frame.getSource().isEmpty());
    }

    @Test public void frameWithOnlyMetadataNoSource()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "TITLE Only Metadata",
	    "LABEL no-source",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals("Only Metadata", frame.getTitle());
	assertEquals("no-source", frame.getLabel());
	assertTrue(frame.getSource().isEmpty());
    }

    // ---- All frame types ----

    @Test public void allFrameTypes()
    {
	for (final var type : PresentationContent.FrameType.values())
	{
	    final var pres = PresentationParser.parsePresentation(List.of(
		"FRAME BEGIN " + type.name(),
		"content for " + type.name(),
		"FRAME END"
	    ));
	    assertEquals(1, pres.getFrames().size());
	    assertEquals(type, pres.getFrames().get(0).getType());
	}
    }

    // ---- FRAME END is required to commit ----

    @Test public void frameWithoutEndIsNotCommitted()
    {
	// No FRAME END — the frame state is committed by end-of-input
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN MARKDOWN",
	    "some text"
	));
	assertEquals(1, pres.getFrames().size());
	assertEquals(PresentationContent.FrameType.MARKDOWN, pres.getFrames().get(0).getType());
	assertEquals(List.of("some text"), pres.getFrames().get(0).getSource());
    }

    // ---- Text between frames is ignored ----

    @Test public void textBetweenFramesIsIgnored()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "first",
	    "FRAME END",
	    "orphan text between frames",
	    "more orphan",
	    "FRAME BEGIN",
	    "second",
	    "FRAME END"
	));
	assertEquals(2, pres.getFrames().size());
	assertEquals(List.of("first"), pres.getFrames().get(0).getSource());
	assertEquals(List.of("second"), pres.getFrames().get(1).getSource());
    }

    // ---- Empty source lines inside frame are preserved ----

    @Test public void emptyLinesInsideSourceArePreserved()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "line 1",
	    "",
	    "line 3",
	    "FRAME END"
	));
	assertEquals(List.of("line 1", "", "line 3"), pres.getFrames().get(0).getSource());
    }

    // ---- Duplicate header values ----

    @Test public void lastHeaderValueWins()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "TITLE EN First",
	    "TITLE EN Second"
	));
	assertEquals("Second", pres.getTitle());
    }

    @Test public void lastFrameMetadataWins()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN",
	    "TITLE First Title",
	    "TITLE Second Title",
	    "content",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	assertEquals("Second Title", pres.getFrames().get(0).getTitle());
    }

    // ---- LISTING type ----

    @Test public void listingFrameWithLanguage()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "FRAME BEGIN LISTING",
	    "LISTING_LANG python",
	    "print('hello')",
	    "FRAME END"
	));
	assertEquals(1, pres.getFrames().size());
	final var frame = pres.getFrames().get(0);
	assertEquals(PresentationContent.FrameType.LISTING, frame.getType());
	assertEquals("python", frame.getListingLang());
    }

    // ---- FRAME BEGIN with whitespace variations ----

    @Test public void frameBeginWithLotsOfWhitespace()
    {
	final var pres = PresentationParser.parsePresentation(List.of(
	    "   FRAME   BEGIN   GNUPLOT   ",
	    "plot sin(x)",
	    "   FRAME   END   "
	));
	assertEquals(1, pres.getFrames().size());
	assertEquals(PresentationContent.FrameType.GNUPLOT, pres.getFrames().get(0).getType());
    }

    // ---- null lines defensive ----

    @Test public void nullLinesInputThrows()
    {
	assertThrows(NullPointerException.class, () ->
	    PresentationParser.parsePresentation(null));
    }
}
