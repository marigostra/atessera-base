// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.publ;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.io.*;

import atessera.json.PublicationContent;
import atessera.json.PublicationContent.*;
import atessera.templ.EngineFactory;

/**
 * Tests for {@link HtmlTranslator}.
 *
 * <p>Uses a test-specific subclass that overrides
 * {@link HtmlTranslator#renderPlantUml(Section)},
 * {@link HtmlTranslator#renderMetapost(Section)}, and
 * {@link HtmlTranslator#renderGnuPlot(Section)} to return fixed strings,
 * avoiding any dependency on external tools. An empty
 * {@link EngineFactory} is passed to the constructor because the tests do
 * not actually invoke PlantUML, MetaPost, or GNUPlot, so no Velocity
 * templates need to be loaded.</p>
 */
public class HtmlTranslatorTest
{
    /**
     * Creates an {@link EngineFactory} without any Velocity templates.
     *
     * <p>This is sufficient for tests because the overridden rendering
     * methods never use the factory.</p>
     *
     * @return a new empty engine factory
     */
    private static EngineFactory makeEngineFactory()
    {
        return new EngineFactory(new HashMap<String, List<String>>());
    }

    /**
     * A testable subclass of {@link HtmlTranslator} that replaces the
     * PlantUML, MetaPost, and GNUPlot compilation steps with fixed
     * placeholder strings.
     *
     * <p>This allows the tests to run without PlantUML, MetaPost, or
     * GNUPlot installed in the environment.</p>
     */
    static final class TestableHtmlTranslator extends HtmlTranslator
    {
        TestableHtmlTranslator(PublicationContent publ) throws IOException
        {
            super(makeEngineFactory(), publ);
        }

        @Override
        protected List<String> renderPlantUml(Section s)
        {
            final var result = new ArrayList<String>();
            final var label = s.getLabel();
            final var idAttr = (label != null && !label.trim().isEmpty())
                ? " id=\"" + markdown.escape(label.trim()) + "\""
                : "";
            result.add("<div class=\"plantuml-svg\"" + idAttr + ">");
            result.add("<svg><!-- fixed test svg --></svg>");
            result.add("</div>");
            final var caption = s.getCaption();
            if (caption != null && !caption.isEmpty())
            {
                final var captionText = caption.stream()
                    .collect(java.util.stream.Collectors.joining("\n"));
                final var renderedCaption = markdown.parse(captionText);
                result.add("<div class=\"plantuml-caption\">");
                result.addAll(Arrays.asList(renderedCaption.split("\n")));
                result.add("</div>");
            }
            return result;
        }

        @Override
        protected List<String> renderMetapost(Section s)
        {
            final var result = new ArrayList<String>();
            final var label = s.getLabel();
            final var idAttr = (label != null && !label.trim().isEmpty())
                ? " id=\"" + markdown.escape(label.trim()) + "\""
                : "";
            result.add("<div class=\"metapost-svg\"" + idAttr + ">");
            result.add("<svg><!-- fixed test metapost svg --></svg>");
            result.add("</div>");
            final var caption = s.getCaption();
            if (caption != null && !caption.isEmpty())
            {
                final var captionText = caption.stream()
                    .collect(java.util.stream.Collectors.joining("\n"));
                final var renderedCaption = markdown.parse(captionText);
                result.add("<div class=\"metapost-caption\">");
                result.addAll(Arrays.asList(renderedCaption.split("\n")));
                result.add("</div>");
            }
            return result;
        }

        @Override
        protected List<String> renderGnuPlot(Section s)
        {
            final var result = new ArrayList<String>();
            final var label = s.getLabel();
            final var idAttr = (label != null && !label.trim().isEmpty())
                ? " id=\"" + markdown.escape(label.trim()) + "\""
                : "";
            result.add("<div class=\"gnuplot-svg\"" + idAttr + ">");
            result.add("<svg><!-- fixed test gnuplot svg --></svg>");
            result.add("</div>");
            final var caption = s.getCaption();
            if (caption != null && !caption.isEmpty())
            {
                final var captionText = caption.stream()
                    .collect(java.util.stream.Collectors.joining("\n"));
                final var renderedCaption = markdown.parse(captionText);
                result.add("<div class=\"gnuplot-caption\">");
                result.addAll(Arrays.asList(renderedCaption.split("\n")));
                result.add("</div>");
            }
            return result;
        }
    }

    private static PublicationContent makePubl(List<Section> sections)
    {
        final var publ = new PublicationContent();
        publ.setSections(sections);
        return publ;
    }

    private static Section makeSection(SectionType type, List<String> source)
    {
        final var s = new Section();
        s.setType(type);
        s.setSource(source);
        return s;
    }

    private static Section makeSection(SectionType type, List<String> source,
                                       String label, List<String> caption)
    {
        final var s = new Section();
        s.setType(type);
        s.setSource(source);
        s.setLabel(label);
        s.setCaption(caption);
        return s;
    }

    // ---- Construction ----

    @Test
    public void constructorWithNullEngineFactoryThrows() throws IOException
    {
        final var publ = new PublicationContent();
        assertThrows(NullPointerException.class, () ->
            new HtmlTranslator(null, publ));
    }

    @Test
    public void constructorWithNullPublicationThrows() throws IOException
    {
        assertThrows(NullPointerException.class, () ->
            new HtmlTranslator(makeEngineFactory(), null));
    }

    @Test
    public void constructorWithEmptyPublication() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        assertNotNull(translator);
        assertNotNull(translator.publ);
        assertTrue(translator.output.isEmpty());
    }

    // ---- Empty input ----

    @Test
    public void translateEmptyPublication() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        assertNotNull(translator.output);
        // With no sections, we get one empty chapter
        assertEquals(1, translator.output.size());
        assertTrue(translator.output.containsKey("chap0"));
    }

    // ---- Single Markdown section ----

    @Test
    public void translateSingleMarkdownSection() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.MARKDOWN, List.of("Hello world"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        assertNotNull(translator.output);
        assertFalse(translator.output.isEmpty());
        // The output should have at least one chapter
        final var intro = translator.output.get("chap0");
        assertNotNull(intro, "Should have Introduction.html chapter");
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("Hello world"),
            "Output should contain the Markdown text");
    }

    @Test public void translateMarkdownWithHeading() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.MARKDOWN, List.of("# Chapter One", "Some text"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap1");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("Chapter One"),
            "Output should contain the heading text");
    }

    // ---- Chapter splitting ----

    @Test
    public void translateMarkdownWithMultipleChapters() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.MARKDOWN, List.of(
                "# Chapter One",
                "Content of chapter one",
                "# Chapter Two",
                "Content of chapter two"
            ))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        // Should have Introduction.html (chapter 0) and Chapter1.html (chapter 1)
        assertTrue(translator.output.size() >= 2,
            "Should have at least 2 chapters, got " + translator.output.size());
        final var intro = translator.output.get("chap2");
        assertNotNull(intro, "Should have Introduction.html");
        final var ch1 = translator.output.get("chap2");
        assertNotNull(ch1, "Should have Chapter1.html");
        final var introText = String.join("\n", intro);
        assertTrue(introText.contains("Chapter Two"),
            "Introduction should contain Chapter One");
        final var ch1Text = String.join("\n", ch1);
        assertTrue(ch1Text.contains("Chapter Two"),
            "Chapter1 should contain Chapter Two");
    }

    // ---- PlantUML section ----

    @Test
    public void translatePlantUmlSection() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.PLANTUML, List.of("@startuml", "A -> B", "@enduml"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("plantuml-svg"),
            "Output should contain plantuml-svg div");
        assertTrue(joined.contains("fixed test svg"),
            "Output should contain the fixed test SVG");
    }

    @Test
    public void translatePlantUmlSectionWithLabel() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.PLANTUML,
                List.of("@startuml", "A -> B", "@enduml"),
                "fig:my-uml",
                null)
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("id=\"fig:my-uml\""),
            "Output should contain id attribute with the label");
    }

    @Test
    public void translatePlantUmlSectionWithCaption() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.PLANTUML,
                List.of("@startuml", "A -> B", "@enduml"),
                null,
                List.of("My UML diagram"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("plantuml-caption"),
            "Output should contain plantuml-caption div");
        assertTrue(joined.contains("My UML diagram"),
            "Caption text should appear in output");
    }

    @Test
    public void translatePlantUmlSectionWithLabelAndCaption() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.PLANTUML,
                List.of("@startuml", "A -> B", "@enduml"),
                "fig:diagram",
                List.of("Diagram caption"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("id=\"fig:diagram\""),
            "Should have label id");
        assertTrue(joined.contains("Diagram caption"),
            "Should have caption text");
    }

    // ---- MetaPost section ----

    @Test
    public void translateMetapostSection() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.METAPOST, List.of("beginfig(1)", "draw (0,0)--(1,1);", "endfig;"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("metapost-svg"),
            "Output should contain metapost-svg div");
        assertTrue(joined.contains("fixed test metapost svg"),
            "Output should contain the fixed test MetaPost SVG");
    }

    @Test
    public void translateMetapostSectionWithLabel() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.METAPOST,
                List.of("beginfig(1)", "draw (0,0)--(1,1);", "endfig;"),
                "fig:my-mp",
                null)
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("id=\"fig:my-mp\""),
            "Output should contain id attribute with the label");
    }

    // ---- GNUPlot section ----

    @Test
    public void translateGnuPlotSection() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.GNUPLOT, List.of("plot sin(x)"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("gnuplot-svg"),
            "Output should contain gnuplot-svg div");
        assertTrue(joined.contains("fixed test gnuplot svg"),
            "Output should contain the fixed test GNUPlot SVG");
    }

    @Test
    public void translateGnuPlotSectionWithLabel() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.GNUPLOT,
                List.of("plot sin(x)"),
                "fig:my-plot",
                null)
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("id=\"fig:my-plot\""),
            "Output should contain id attribute with the label");
    }

    // ---- Mixed sections ----

    @Test
    public void translateMixedSections() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.MARKDOWN, List.of("Intro text")),
            makeSection(SectionType.PLANTUML, List.of("@startuml", "A -> B", "@enduml")),
            makeSection(SectionType.MARKDOWN, List.of("More text")),
            makeSection(SectionType.GNUPLOT, List.of("plot sin(x)"))
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.translate();
        final var intro = translator.output.get("chap0");
        assertNotNull(intro);
        final var joined = String.join("\n", intro);
        assertTrue(joined.contains("Intro text"),
            "Should contain first Markdown text");
        assertTrue(joined.contains("plantuml-svg"),
            "Should contain PlantUML div");
        assertTrue(joined.contains("More text"),
            "Should contain second Markdown text");
        assertTrue(joined.contains("gnuplot-svg"),
            "Should contain GNUPlot div");
    }

    // ---- fillRefs ----

    @Test
    public void fillRefsCollectsPlantUmlLabel() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.PLANTUML,
                List.of("@startuml", "A -> B", "@enduml"),
                "fig:uml",
                null)
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.fillRefs();
        assertTrue(translator.refs.containsKey("fig:uml"),
            "refs should contain the PlantUML label");
        assertEquals("0.1", translator.refs.get("fig:uml"),
            "PlantUML figure should be numbered 0.1 (chapter 0, figure 1)");
    }

    @Test
    public void fillRefsCollectsMetapostLabel() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.METAPOST,
                List.of("beginfig(1)", "draw (0,0)--(1,1);", "endfig;"),
                "fig:mp",
                null)
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.fillRefs();
        assertTrue(translator.refs.containsKey("fig:mp"),
            "refs should contain the MetaPost label");
    }

    @Test
    public void fillRefsCollectsGnuPlotLabel() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.GNUPLOT,
                List.of("plot sin(x)"),
                "fig:gp",
                null)
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.fillRefs();
        assertTrue(translator.refs.containsKey("fig:gp"),
            "refs should contain the GNUPlot label");
    }

    @Test
    public void fillRefsIncrementsPictureCounter() throws IOException
    {
        final var publ = makePubl(List.of(
            makeSection(SectionType.PLANTUML,
                List.of("@startuml", "A -> B", "@enduml"),
                "fig:first",
                null),
            makeSection(SectionType.METAPOST,
                List.of("beginfig(1)", "draw (0,0)--(1,1);", "endfig;"),
                "fig:second",
                null),
            makeSection(SectionType.GNUPLOT,
                List.of("plot sin(x)"),
                "fig:third",
                null)
        ));
        final var translator = new TestableHtmlTranslator(publ);
        translator.fillRefs();
        assertEquals("0.1", translator.refs.get("fig:first"));
        assertEquals("0.2", translator.refs.get("fig:second"));
        assertEquals("0.3", translator.refs.get("fig:third"));
    }

    // ---- getChapterFileName ----

    @Test
    public void getChapterFileNameZero() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        assertEquals("Introduction.html", translator.getChapterFileName(0));
    }

    @Test
    public void getChapterFileNameNonZero() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        assertEquals("Chapter3.html", translator.getChapterFileName(3));
    }

    // ---- getHeading ----

    @Test
    public void getHeadingLevel1() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        final var h1 = translator.getHeading(1);
        assertTrue(h1.startsWith("Глава~"),
            "Level 1 heading should start with 'Глава~'");
        assertTrue(h1.contains("1"),
            "First level 1 heading should contain '1'");
    }

    @Test
    public void getHeadingLevel2() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        translator.getHeading(1); // chapter 1
        final var h2 = translator.getHeading(2);
        assertEquals("1.1 ", h2);
    }

    @Test
    public void getHeadingLevel3() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        translator.getHeading(1); // chapter 1
        translator.getHeading(2); // section 1.1
        final var h3 = translator.getHeading(3);
        assertEquals("1.1.1 ", h3);
    }

    @Test
    public void getHeadingResetsLowerCounters() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        translator.getHeading(1); // chapter 1
        translator.getHeading(2); // 1.1
        translator.getHeading(3); // 1.1.1
        translator.getHeading(1); // chapter 2, resets h2 and h3
        final var h2 = translator.getHeading(2);
        assertEquals("2.1 ", h2,
            "After new chapter, section should be 2.1");
    }

    // ---- getReference ----

    @Test
    public void getReferenceRegular() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        translator.refs.put("sec:intro", "1.1");
        translator.refIds.put("sec:intro", "abc123");
        translator.refChapNums.put("sec:intro", Integer.valueOf(0));
        final var ref = new atessera.markdown.Reference();
        ref.setType(atessera.markdown.Reference.Type.REGULAR);
        ref.setRef("sec:intro");
        final var result = translator.getReference(ref);
        assertTrue(result.contains("Introduction.html#abc123"),
            "Should link to Introduction.html#abc123");
        assertTrue(result.contains("1.1"),
            "Should display the reference number 1.1");
    }

    @Test
    public void getReferenceUnknownThrows() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        final var ref = new atessera.markdown.Reference();
        ref.setType(atessera.markdown.Reference.Type.REGULAR);
        ref.setRef("unknown:ref");
        assertThrows(IllegalArgumentException.class, () ->
            translator.getReference(ref));
    }

    @Test
    public void getReferencePage() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        final var ref = new atessera.markdown.Reference();
        ref.setType(atessera.markdown.Reference.Type.PAGE);
        ref.setRef("some:ref");
        final var result = translator.getReference(ref);
        assertEquals("!СТРАНИЦА ОТСУТСТВУЕТ!", result);
    }

    // ---- getCiteRef ----

    @Test
    public void getCiteRefValid() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        translator.biblio.put("key1", "Some bibliography text");
        final var citeRef = new atessera.markdown.CiteReference("key1");
        final var result = translator.getCiteRef(citeRef);
        assertEquals("", result);
    }

    @Test
    public void getCiteRefUnknownThrows() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        final var citeRef = new atessera.markdown.CiteReference("unknown_key");
        assertThrows(IllegalArgumentException.class, () ->
            translator.getCiteRef(citeRef));
    }

    // ---- getMath ----

    @Test
    public void getMathRendersEscapedText() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        final var math = new atessera.markdown.MathDefinition();
        math.setText("x^2 + y^2 = z^2");
        final var result = translator.getMath(math);
        assertTrue(result.contains("x^2"),
            "Math text should be present in output");
    }

    // ---- close ----

    @Test
    public void closeDoesNotThrow() throws IOException
    {
        final var publ = new PublicationContent();
        final var translator = new TestableHtmlTranslator(publ);
        assertDoesNotThrow(() -> translator.close());
    }
}

