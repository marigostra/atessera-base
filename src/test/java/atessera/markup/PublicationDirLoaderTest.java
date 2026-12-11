// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import java.nio.file.*;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;
import org.junit.jupiter.api.io.TempDir;

import atessera.json.*;
import atessera.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link PublicationDirLoader}.
 */
public class PublicationDirLoaderTest
{
    @TempDir
    Path tempDir;

    // ---- Basic loading ----

    @Test public void emptyDirectoryProducesEmptyContent() throws Exception
    {
	final var content = new PublicationDirLoader(tempDir).load();
	assertNotNull(content);
	assertNull(content.getTitle());
	assertNull(content.getAbs());
	assertNotNull(content.getSections());
	assertTrue(content.getSections().isEmpty());
    }

    @Test public void singleMarkdownFile() throws Exception
    {
	final var md = tempDir.resolve("intro.md");
	TextUtils.writeTextFile(md, List.of("# Heading", "Some text"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertNotNull(content.getSections());
	assertEquals(1, content.getSections().size());

	final var section = content.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertNull(section.getLabel());
	assertNull(section.getListingLang());
	assertEquals(List.of("# Heading", "Some text"), section.getSource());
    }

    @Test public void unsupportedExtensionIsIgnored() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("intro.md"), List.of("Markdown"));
	TextUtils.writeTextFile(tempDir.resolve("notes.txt"), List.of("Ignored"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertEquals(1, content.getSections().size());
	assertEquals(PublicationContent.SectionType.MARKDOWN,
	    content.getSections().get(0).getType());
    }

    @Test public void filesAreSortedByPath() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("10-first.md"), List.of("First"));
	TextUtils.writeTextFile(tempDir.resolve("02-second.md"), List.of("Second"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertEquals(2, content.getSections().size());
	assertEquals("second", content.getSections().get(0).getLabel());
	assertEquals("first", content.getSections().get(1).getLabel());
	assertEquals(List.of("Second"), content.getSections().get(0).getSource());
	assertEquals(List.of("First"), content.getSections().get(1).getSource());
    }

    // ---- Abstract files ----

    @Test public void markdownAbstractIsLoaded() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("abstract.md"), List.of("Abstract text"));
	TextUtils.writeTextFile(tempDir.resolve("intro.md"), List.of("Intro"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertNotNull(content.getAbs());
	assertEquals(PublicationContent.SectionType.MARKDOWN, content.getAbs().getType());
	assertEquals(List.of("Abstract text"), content.getAbs().getSource());

	// The abstract must not also appear in the regular section list.
	assertEquals(1, content.getSections().size());
	assertEquals(List.of("Intro"), content.getSections().get(0).getSource());
    }

    @Test public void latexAbstractIsLoaded() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("abstract.tex"),
	    List.of("\\begin{abstract}", "Abstract", "\\end{abstract}"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertNotNull(content.getAbs());
	assertEquals(PublicationContent.SectionType.LATEX, content.getAbs().getType());
	assertEquals(List.of("\\begin{abstract}", "Abstract", "\\end{abstract}"),
	    content.getAbs().getSource());
	assertTrue(content.getSections().isEmpty());
    }

    @Test public void markdownAbstractTakesPrecedenceOverLatex() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("abstract.md"), List.of("Markdown abstract"));
	TextUtils.writeTextFile(tempDir.resolve("abstract.tex"), List.of("LaTeX abstract"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertNotNull(content.getAbs());
	assertEquals(PublicationContent.SectionType.MARKDOWN, content.getAbs().getType());
	assertEquals(List.of("Markdown abstract"), content.getAbs().getSource());
    }

    // ---- INFO.txt metadata ----

    @Test public void infoTxtMetadataIsApplied() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("INFO.txt"), List.of(
	    "TITLE My Publication",
	    "AUTHORS Alice, Bob",
	    "DATE 2025-01-15",
	    "LOCATION Tomsk",
	    "BOOK-TYPE hardcover",
	    "TITLE-PAGE-TOP-NOTE Top note",
	    "TITLE-PAGE-BOTTOM-NOTE Bottom note"
	));
	TextUtils.writeTextFile(tempDir.resolve("intro.md"), List.of("Intro"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertEquals("My Publication", content.getTitle());
	assertEquals("Alice, Bob", content.getAuthors());
	assertEquals("2025-01-15", content.getDate());
	assertEquals("Tomsk", content.getLocation());
	assertEquals("hardcover", content.getBookType());
	assertEquals("Top note", content.getTitlePageTopNote());
	assertEquals("Bottom note", content.getTitlePageBottomNote());
    }

    @Test public void missingInfoTxtLeavesMetadataEmpty() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("intro.md"), List.of("Intro"));

	final var content = new PublicationDirLoader(tempDir).load();
	assertNull(content.getTitle());
	assertNull(content.getAuthors());
	assertNull(content.getDate());
	assertNull(content.getLocation());
    }

    // ---- Listing captions ----

    @Test public void listingFileExtractsCaption() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("code.java"), List.of(
	    "# CAPTION: Example listing",
	    "public class A {}"
	));

	final var content = new PublicationDirLoader(tempDir).load();
	assertEquals(1, content.getSections().size());

	final var section = content.getSections().get(0);
	assertEquals(PublicationContent.SectionType.LISTING, section.getType());
	assertEquals("Java", section.getListingLang());
	assertEquals(List.of("Example listing"), section.getCaption());
	assertEquals(List.of("public class A {}"), section.getSource());
    }

    @Test public void markdownFileDoesNotExtractCaption() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("intro.md"), List.of(
	    "# CAPTION: Not a listing caption",
	    "Text"
	));

	final var content = new PublicationDirLoader(tempDir).load();
	final var section = content.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, section.getType());
	assertNull(section.getCaption());
	assertEquals(List.of("# CAPTION: Not a listing caption", "Text"),
	    section.getSource());
    }

    // ---- PUBL files ----

    @Test public void publFileIsParsedWithHeadersDisabled() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("chapter.publ"), List.of(
	    "TITLE Should Not Apply",
	    "SECTION BEGIN LATEX",
	    "LABEL sec:latex",
	    "\\section{Intro}",
	    "SECTION END",
	    "SECTION BEGIN GNUPLOT",
	    "plot sin(x)",
	    "SECTION END"
	));

	final var content = new PublicationDirLoader(tempDir).load();

	// Global headers are disabled, so the TITLE line becomes a Markdown
	// section rather than a publication title.
	assertNull(content.getTitle());
	assertEquals(3, content.getSections().size());

	final var markdown = content.getSections().get(0);
	assertEquals(PublicationContent.SectionType.MARKDOWN, markdown.getType());
	assertEquals(List.of("TITLE Should Not Apply"), markdown.getSource());

	final var latex = content.getSections().get(1);
	assertEquals(PublicationContent.SectionType.LATEX, latex.getType());
	assertEquals("sec:latex", latex.getLabel());
	assertEquals(List.of("\\section{Intro}"), latex.getSource());

	final var gnuplot = content.getSections().get(2);
	assertEquals(PublicationContent.SectionType.GNUPLOT, gnuplot.getType());
	assertEquals(List.of("plot sin(x)"), gnuplot.getSource());
    }

    @Test public void publFileWithoutSectionsProducesNoSections() throws Exception
    {
	TextUtils.writeTextFile(tempDir.resolve("empty.publ"), List.of());

	final var content = new PublicationDirLoader(tempDir).load();
	assertNotNull(content.getSections());
	assertTrue(content.getSections().isEmpty());
    }

    // ---- Constructor validation ----

    @Test public void nullDirectoryThrows()
    {
	assertThrows(NullPointerException.class, () -> new PublicationDirLoader(null));
    }
}

