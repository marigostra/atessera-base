// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import atessera.json.*;

public class PublicationParserTest
{
    // Empty input
    @Test public void emptyInput()
    {
	final var publ = PublicationParser.parsePublication(List.of());
	assertNotNull(publ);
	assertNull(publ.getTitle());
	assertNull(publ.getSections());
    }

    // Global headers
    @Test public void singleTitleHeader()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TITLE EN Hello World"
	));
	assertNull(publ.getOutFile());
	assertEquals("Hello World", publ.getTitle());
	assertNull(publ.getSubtitle());
	assertNull(publ.getAuthors());
	assertNull(publ.getDate());
	assertNull(publ.getLocation());
    }

        @Test public void singleTitleHeaderNoLang()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TITLE Hello World"
	));
	assertNull(publ.getOutFile());
	assertEquals("Hello World", publ.getTitle());
	assertNull(publ.getSubtitle());
	assertNull(publ.getAuthors());
	assertNull(publ.getDate());
	assertNull(publ.getLocation());
    }

    @Test public void allGlobalHeaders()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TYPE PAPER",
	    "OUTPUT paper.pdf",
	    "TITLE EN My Publication",
	    "SUBTITLE A Deep Dive",
	    "AUTHORS Alice, Bob",
	    "DATE 2025-01-15",
	    "LOCATION Tomsk",
	    "PUBLISHED In Proceedings",
	    "INSTITUTE Tomsk State University",
	    "KEYWORDS java, ci",
	    "ISBN 123-4-567-89012-3",
	    "COPYRIGHT (c) 2025",
	    "UDK 004.4",
	    "BBK 32.973",
	    "BOOK-TYPE hardcover",
	    "TITLE-PAGE-TOP-NOTE Top note",
	    "TITLE-PAGE-BOTTOM-NOTE Bottom note"
	));
	assertEquals(PublicationContent.Type.PAPER, publ.getType());
	assertEquals("paper.pdf", publ.getOutFile());
	assertEquals("My Publication", publ.getTitle());
	assertEquals("A Deep Dive", publ.getSubtitle());
	assertEquals("Alice, Bob", publ.getAuthors());
	assertEquals("2025-01-15", publ.getDate());
	assertEquals("Tomsk", publ.getLocation());
	assertEquals("In Proceedings", publ.getPublished());
	assertEquals("Tomsk State University", publ.getOrg());
	assertEquals("java, ci", publ.getKeywords());
	assertEquals("123-4-567-89012-3", publ.getIsbn());
	assertEquals("(c) 2025", publ.getCopyright());
	assertEquals("004.4", publ.getUdk());
	assertEquals("32.973", publ.getBbk());
	assertEquals("hardcover", publ.getBookType());
	assertEquals("Top note", publ.getTitlePageTopNote());
	assertEquals("Bottom note", publ.getTitlePageBottomNote());
    }

    @Test public void globalHeadersWithLeadingWhitespace()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "  TITLE EN Padded",
	    "\tSUBTITLE Also Padded"
	));
	assertEquals("Padded", publ.getTitle());
	assertEquals("Also Padded", publ.getSubtitle());
    }

    @Test public void globalHeadersWithComments()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "# TODO: It's just a test",
	    "  TITLE Padded",
	    "\tSUBTITLE Also Padded"
	));
	assertEquals("Padded", publ.getTitle());
	assertEquals("Also Padded", publ.getSubtitle());
    }

    @Test public void globalHeadersWithEmptyLinesBetween()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TITLE EN First",
	    "",
	    "  ",
	    "SUBTITLE Second"
	));
	assertEquals("First", publ.getTitle());
	assertEquals("Second", publ.getSubtitle());
    }

    @Test public void titleKeywordWithoutValueIsNotAHeader()
    {
	// "TITLE" alone does not match "TITLE <text>", so it becomes body
	// content in the implicit Markdown section.
	final var publ = PublicationParser.parsePublication(List.of(
	    "TITLE"
	));
	assertNull(publ.getTitle());
	assertNotNull(publ.getSections());
	assertEquals(1, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.MARKDOWN, publ.getSections().get(0).getType());
	assertEquals(List.of("TITLE"), publ.getSections().get(0).getSource());
    }

    @Test public void unknownTypeIsNull()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TYPE BOGUS"
	));
	assertNull(publ.getType());
    }

    @Test public void typeIsCaseInsensitive()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TYPE book"
	));
	assertEquals(PublicationContent.Type.BOOK, publ.getType());
    }

    // ---- Implicit Markdown body ----

    @Test public void plainBodyBecomesImplicitMarkdown()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "Hello world",
	    "Second line"
	));
	assertNotNull(publ.getSections());
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertNull(section.getId());
	assertNull(section.getLabel());
	assertNull(section.getListingLang());
	assertNull(section.getCaption());
	assertEquals(List.of("Hello world", "Second line"), section.getSource());
    }

    @Test public void implicitMarkdownAroundExplicitSections()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "Intro markdown.",
	    "",
	    "SECTION BEGIN LATEX",
	    "LABEL sec:latex",
	    "\\section{Intro}",
	    "SECTION END",
	    "",
	    "More markdown.",
	    "SECTION BEGIN GNUPLOT",
	    "plot sin(x)",
	    "SECTION END",
	    "Final markdown."
	));
	assertEquals(5, publ.getSections().size());

	final var s0 = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, s0.getType());
	assertEquals(List.of("Intro markdown.", ""), s0.getSource());

	final var s1 = publ.getSections().get(1);
	assertEquals(PublicationContent.SectionType.LATEX, s1.getType());
	assertEquals("sec:latex", s1.getLabel());
	assertEquals(List.of("\\section{Intro}"), s1.getSource());

	final var s2 = publ.getSections().get(2);
	assertEquals(PublicationContent.SectionType.MARKDOWN, s2.getType());
	assertEquals(List.of("", "More markdown."), s2.getSource());

	final var s3 = publ.getSections().get(3);
	assertEquals(PublicationContent.SectionType.GNUPLOT, s3.getType());
	assertEquals(List.of("plot sin(x)"), s3.getSource());

	final var s4 = publ.getSections().get(4);
	assertEquals(PublicationContent.SectionType.MARKDOWN, s4.getType());
	assertEquals(List.of("Final markdown."), s4.getSource());
    }

    @Test public void adjacentExplicitSectionsProduceNoMarkdownBetween()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "\\latex",
	    "SECTION END",
	    "SECTION BEGIN GNUPLOT",
	    "plot sin(x)",
	    "SECTION END"
	));
	assertEquals(2, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.LATEX, publ.getSections().get(0).getType());
	assertEquals(PublicationContent.SectionType.GNUPLOT, publ.getSections().get(1).getType());
    }

    @Test public void explicitMarkdownSectionIsNotSupported()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "before",
	    "SECTION BEGIN MARKDOWN",
	    "ID intro",
	    "content",
	    "SECTION END",
	    "after"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertNull(section.getId());
	assertEquals(List.of(
		"before",
		"SECTION BEGIN MARKDOWN",
		"ID intro",
		"content",
		"SECTION END",
		"after"), section.getSource());
    }

    @Test public void sectionBeginWithoutTypeIsOrdinaryText()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN",
	    "content",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertEquals(List.of("SECTION BEGIN", "content", "SECTION END"), section.getSource());
    }

    @Test public void sectionBeginUnknownTypeIsOrdinaryText()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN BOGUS_TYPE",
	    "content",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertEquals(List.of("SECTION BEGIN BOGUS_TYPE", "content", "SECTION END"), section.getSource());
    }

    @Test public void straySectionEndIsOrdinaryText()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "before",
	    "SECTION END",
	    "after"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertEquals(List.of("before", "SECTION END", "after"), section.getSource());
    }

    @Test public void metadataKeywordsAreOrdinaryTextInImplicitMarkdown()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "ID intro",
	    "LABEL sec:intro",
	    "LISTING_LANG java",
	    "CAPTION A caption",
	    "Source line"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertNull(section.getId());
	assertNull(section.getLabel());
	assertNull(section.getListingLang());
	assertNull(section.getCaption());
	assertEquals(List.of(
		"ID intro",
		"LABEL sec:intro",
		"LISTING_LANG java",
		"CAPTION A caption",
		"Source line"), section.getSource());
    }

    @Test public void implicitMarkdownAtEndIsCommitted()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "Some markdown",
	    "text"
	));
	assertEquals(1, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.MARKDOWN, publ.getSections().get(0).getType());
	assertEquals(List.of("Some markdown", "text"), publ.getSections().get(0).getSource());
    }

    // ---- Explicit non-Markdown sections ----

    @Test public void singleSectionLatexType()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "\\section{Intro}",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.LATEX, publ.getSections().get(0).getType());
    }

    @Test public void singleSectionCaseInsensitiveType()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN latex",
	    "content",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.LATEX, publ.getSections().get(0).getType());
    }

    @Test public void sectionWithAllMetadata()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LISTING",
	    "ID intro",
	    "LABEL sec:intro",
	    "LISTING_LANG java",
	    "CAPTION A caption",
	    "Source line 1",
	    "Source line 2",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.LISTING, section.getType());
	assertEquals("intro", section.getId());
	assertEquals("sec:intro", section.getLabel());
	assertEquals("java", section.getListingLang());
	assertEquals(List.of("A caption"), section.getCaption());
	assertEquals(List.of("Source line 1", "Source line 2"), section.getSource());
    }

    @Test public void sectionMetadataEmptyLinesBeforeMetadata()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "",
	    "  ",
	    "ID After Blank",
	    "source",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.LATEX, section.getType());
	assertEquals("After Blank", section.getId());
	assertEquals(List.of("source"), section.getSource());
    }

    @Test public void sectionMetadataEmptyLineAfterMetadataStartsSource()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "LABEL sec:test",
	    "",
	    "source line",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals("sec:test", section.getLabel());
	assertEquals(List.of("", "source line"), section.getSource());
    }

    @Test public void sectionMetadataNonMetadataLineStartsSource()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "LABEL sec:test",
	    "first source line",
	    "second source line",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals("sec:test", section.getLabel());
	assertEquals(List.of("first source line", "second source line"), section.getSource());
    }

    @Test public void sectionNoMetadataAtAll()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "just content",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertNull(section.getId());
	assertEquals(List.of("just content"), section.getSource());
    }

    // ---- Headers and sections together ----

    @Test public void headersAndImplicitMarkdown()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TITLE My Publication",
	    "AUTHORS Me",
	    "INSTITUTE Tomsk State University",
	    "",
	    "Intro markdown",
	    "# Heading",
	    "Body text"
	));
	assertEquals("My Publication", publ.getTitle());
	assertEquals("Me", publ.getAuthors());
	assertEquals("Tomsk State University", publ.getOrg());
	assertEquals(1, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.MARKDOWN, publ.getSections().get(0).getType());
	assertEquals(List.of("Intro markdown", "# Heading", "Body text"), publ.getSections().get(0).getSource());
    }

    // ---- Section with empty source ----

    @Test public void sectionWithEmptySource()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.LATEX, section.getType());
	assertTrue(section.getSource().isEmpty());
    }

    @Test public void sectionWithOnlyMetadataNoSource()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "ID only-metadata",
	    "LABEL no-source",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.LATEX, section.getType());
	assertEquals("only-metadata", section.getId());
	assertEquals("no-source", section.getLabel());
	assertTrue(section.getSource().isEmpty());
    }

    // ---- All section types ----

    @Test public void allNonMarkdownSectionTypes()
    {
	for (final var type : PublicationContent.SectionType.values())
	{
	    if (type == PublicationContent.SectionType.MARKDOWN)
		continue;
	    final var publ = PublicationParser.parsePublication(List.of(
		"SECTION BEGIN " + type.name(),
		"content for " + type.name(),
		"SECTION END"
	    ));
	    assertEquals(1, publ.getSections().size());
	    assertEquals(type, publ.getSections().get(0).getType());
	}
    }

    // ---- Explicit section without SECTION END ----

    @Test public void sectionWithoutEndIsCommitted()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "some text"
	));
	assertEquals(1, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.LATEX, publ.getSections().get(0).getType());
	assertEquals(List.of("some text"), publ.getSections().get(0).getSource());
    }

    // ---- Empty source lines inside explicit section are preserved ----

    @Test public void emptyLinesInsideSourceArePreserved()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "line 1",
	    "",
	    "line 3",
	    "SECTION END"
	));
	assertEquals(List.of("line 1", "", "line 3"), publ.getSections().get(0).getSource());
    }

    // ---- Duplicate header values ----

    @Test public void lastHeaderValueWins()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "TITLE First",
	    "TITLE Second"
	));
	assertEquals("Second", publ.getTitle());
    }

    @Test public void lastSectionMetadataWins()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LATEX",
	    "ID First Id",
	    "ID Second Id",
	    "content",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	assertEquals("Second Id", publ.getSections().get(0).getId());
    }

    // ---- LISTING type ----

    @Test public void listingSectionWithLanguage()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "SECTION BEGIN LISTING",
	    "LISTING_LANG python",
	    "print('hello')",
	    "SECTION END"
	));
	assertEquals(1, publ.getSections().size());
	final var section = publ.getSections().get(0);
	assertEquals(PublicationContent.SectionType.LISTING, section.getType());
	assertEquals("python", section.getListingLang());
    }

    // ---- SECTION BEGIN with whitespace variations ----

    @Test public void sectionBeginWithLotsOfWhitespace()
    {
	final var publ = PublicationParser.parsePublication(List.of(
	    "   SECTION   BEGIN   GNUPLOT   ",
	    "plot sin(x)",
	    "   SECTION   END   "
	));
	assertEquals(1, publ.getSections().size());
	assertEquals(PublicationContent.SectionType.GNUPLOT, publ.getSections().get(0).getType());
    }

    // ---- null lines defensive ----

    @Test public void nullLinesInputThrows()
    {
	assertThrows(NullPointerException.class, () ->
	    PublicationParser.parsePublication(null));
    }
}

