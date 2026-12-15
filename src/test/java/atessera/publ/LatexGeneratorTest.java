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

public class LatexGeneratorTest
{
    private Markdown m = null;

    @Test void verySimple()
    {
	assertEquals("123", m.parse("123").trim());
	assertEquals("Project <<Alpha Tessera>>", m.parse("Project <<Alpha Tessera>>").trim());
    }

    @Test void bold()
    {
	assertEquals("{\\bf Bold text}", m.parse("**Bold text**").trim());
	assertEquals("This is a text with {\\bf a bold fragment}.", m.parse("This is a text with **a bold fragment**.").trim());
		assertEquals("This is a text with {\\bf a bold * fragment}.", m.parse("This is a text with **a bold \\* fragment**.").trim());
				assertEquals("This is a text with {\\bf a bold ** fragment}.", m.parse("This is a text with **a bold \\*\\* fragment**.").trim());
	assertEquals("This is a text with **stars**.", m.parse("This is a text with \\*\\*stars**.").trim());
	assertEquals("The environment variable {\\bf \\$PATH}", m.parse("The environment variable **$PATH**").trim());
    }

    @Test void italic()
    {
	assertEquals("{\\it Italic text}", m.parse("*Italic text*").trim());
	assertEquals("This is a text with {\\it a italic fragment}.", m.parse("This is a text with *a italic fragment*.").trim());
		assertEquals("This is a text with {\\it a italic * fragment}.", m.parse("This is a text with *a italic \\* fragment*.").trim());
	assertEquals("This is a text with *stars*.", m.parse("This is a text with \\*stars*.").trim());
	assertEquals("The environment variable {\\it \\$PATH}", m.parse("The environment variable *$PATH*").trim());
    }

            @Test void refBrackets()
     {
		assertEquals("This is [] inside of a text.", m.parse("This is [] inside of a text.").trim());
				assertEquals("This is [text in brackets] inside of a text.", m.parse("This is [text in brackets] inside of a text.").trim());
     }


        @Test void href()
     {
	final var r = m.parse(List.of("[LinkText](http://LinkAddr)"));
	assertNotNull(r);
	assertEquals(1, r.size());
	assertEquals("\\href{http://LinkAddr}{LinkText}", r.get(0));
		assertEquals("This is [an escaped link](https:{\\slash}{\\slash}marigostra.ru).", m.parse("This is \\[an escaped link](https://marigostra.ru).").trim());
     }


    @Test void backslash()
    {
		assertEquals("This is a {\\textbackslash} in a text.", m.parse("This is a \\ in a text.").trim());
				assertEquals("This is a {\\textbackslash} in a text.", m.parse("This is a \\\\ in a text.").trim());
								assertEquals("This is {\\textbackslash}{\\textbackslash} in a text.", m.parse("This is \\\\\\ in a text.").trim());
																assertEquals("This is {\\textbackslash}{\\textbackslash} in a text.", m.parse("This is \\\\\\\\ in a text.").trim());
    }

        @Test void nonBreakableSpace()
    {
	final var res = m.parse("Это всё будет в~будущем.");
	assertEquals("Это всё будет в~будущем.", res.trim());
			assertEquals("This is \\textasciitilde{} inside of a text.", m.parse("This is \\~ inside of a text.").trim());
    }

            @Test void quotes()
    {
				assertEquals("This is a <<quoted text>>.", m.parse("This is a <<quoted text>>.").trim());
								assertEquals("This is a ``quoted text''.", m.parse("This is a ``quoted text''.").trim());
								//TODO: Escaping of closing quotes doesn't work
																assertEquals("This is a {`}{`}quoted text''.", m.parse("This is a \\`\\`quoted text\\'\\'.").trim());
    }

	

        @Test void multipleLatexChars()
    {
	final var r = m.parse(List.of("Это текст. Курс $1 = 0.5%. Это ничего ^не^ означает."));
	assertNotNull(r);
	assertEquals(1, r.size());
	assertEquals("Это текст. Курс \\$1 = 0.5\\%. Это ничего \\textasciicircum{}не\\textasciicircum{} означает.", r.get(0));
    }


    @Test void unorderedList()
    {
	final var res = m.parse(List.of("* Item 1",
				       "* Item 2"));
	assertNotNull(res);
	assertEquals(8, res.size());
	assertEquals("\\begin{itemize}", res.get(0));
			assertEquals("\\item{", res.get(1));
						assertEquals("Item 1", res.get(2));
												assertEquals("}", res.get(3));
															assertEquals("\\item{", res.get(4));
						assertEquals("Item 2", res.get(5));
												assertEquals("}", res.get(6));
																								assertEquals("\\end{itemize}", res.get(7));
    }

    @Test void unorderedListEscaping()
    {
	assertEquals("* A line with an asterisk.", m.parse("\\* A line with an asterisk.").trim());
    }

    @Test void orderedList()
    {
	final var res = m.parse(List.of("1. Item 1",
				       "2. Item 2"));
	assertNotNull(res);
	assertEquals(8, res.size());
	assertEquals("\\begin{enumerate}", res.get(0));
			assertEquals("\\item{", res.get(1));
						assertEquals("Item 1", res.get(2));
												assertEquals("}", res.get(3));
															assertEquals("\\item{", res.get(4));
						assertEquals("Item 2", res.get(5));
												assertEquals("}", res.get(6));
																								assertEquals("\\end{enumerate}", res.get(7));
    }


    @Test void chapter()
    {
	final var r = m.parse(List.of("# Heading 1"));
	assertNotNull(r);
	assertEquals(2, r.size());
	assertEquals("\\needspace{6cm}", r.get(0));
	assertEquals("\\chapter{Heading 1}", r.get(1));
    }

        @Test void dollarSimple()
    {
	final var res = m.parse("Надбавка составила $10.");
	assertEquals("Надбавка составила \\$10.", res.trim());
    }

        @Test void percentSimple()
    {
	final var res = m.parse("Надбавка составила 10%.");
	assertEquals("Надбавка составила 10\\%.", res.trim());
    }

        @Test void paragraphSimple()
    {
	assertEquals("123\n\n321", m.parse("123\n\n321").trim());
    }

    @Test void labelSimple()
    {
	final var res = m.parse("@@ Proba @@");
	assertEquals("\\label{Proba}", res.trim());
    }

            @Test void citeSimple()
    {
	final var res = m.parse("This is the text with [#testing-reference].");
	assertEquals("This is the text with \\cite{testing-reference}.", res.trim());
    }

        @Test void refSimple()
    {
	final var res = m.parse("This is the text with [@testing-reference].");
	assertEquals("This is the text with \\ref{testing-reference}.", res.trim());
    }

                @Test void mathInlineSimple()
    {
	final var res = m.parse("Math is [$a+b].");
	assertEquals("Math is $a+b$.", res.trim());
    }

                    @Test void mathInlineWithBrackets()
    {
	final var res = m.parse("Math is [$a\\[+\\]b].");
	assertEquals("Math is $a[+]b$.", res.trim());
    }

                        @Test void mathBlock()
    {
	final var res = m.parse("\n$$a+b$$\n");
	assertEquals("$$a+b$$", res.trim());
    }

            @Test void codeInlineSimple()
    {
	assertEquals("{\\ttfamily monospaced}", m.parse("```monospaced```").trim());
	assertEquals("Переменная {\\ttfamily \\$PATH}", m.parse("Переменная ```$PATH```").trim());
 assertEquals("Каталог {\\ttfamily \\textasciitilde{}/.ssh}", m.parse("Каталог ```~/.ssh```").trim());
  assertEquals("Ключ {\\ttfamily {-}{-}help}", m.parse("Ключ ```--help```").trim());
    }

                @Test void codeEscaping()
    {
	assertEquals("This is a text with {`} inside.", m.parse("This is a text with \\` inside.").trim());
		assertEquals("This is a text with {`}{`}{`} inside.", m.parse("This is a text with \\`\\`\\` inside.").trim());
				assertEquals("This is a text with {`}{`}{`}an escaped code block{`}{`}{`} inside.", m.parse("This is a text with \\`\\`\\`an escaped code block\\`\\`\\` inside.").trim());
    }

        @Test void codeInlineUrlRegexp()
    {
	var res = m.parse(List.of("```^https?://([^/]+)(/.*){0,1}$```"));
	assertNotNull(res);
	assertEquals("{\\ttfamily \\textasciicircum{}https?://([\\textasciicircum{}/]+)(/.*)\\{0,1\\}\\$}", res.get(0));
    }

            @Test void codeIndented()
    {
	final var r = m.parse(List.of("    Code block"));
	assertNotNull(r);
	assertEquals(5, r.size());
	assertEquals("{\\footnotesize", r.get(0));
	assertEquals("\\begin{verbatim}", r.get(1));
	assertEquals("Code block", r.get(2));
	assertEquals("\\end{verbatim}", r.get(3));
	assertEquals("}", r.get(4));
    }

                @Test void codeFenced()
    {
	final var r = m.parse(List.of("```", "Code block", "```"));
	assertNotNull(r);
	assertEquals(5, r.size());
	assertEquals("{\\footnotesize", r.get(0));
	assertEquals("\\begin{verbatim}", r.get(1));
	assertEquals("Code block", r.get(2));
	assertEquals("\\end{verbatim}", r.get(3));
	assertEquals("}", r.get(4));
    }

        @Test void columnsEmpty()
    {
	var res = m.parse(List.of(
				      "> [||]",
				      ">"
				      ));
	assertNotNull(res);
	assertEquals(2, res.size());
	assertEquals("\\begin{columns}[t]", res.get(0));
		assertEquals("\\end{columns}", res.get(1));
	    }

        @Test void blockWithCaption()
    {
	var res = m.parse(List.of(
				      "> Заголовок",
				      "> Текст"
				      ));
	assertNotNull(res);
	assertEquals(3, res.size());
	assertEquals("\\begin{block}{Заголовок}", res.get(0));
	assertEquals("Текст", res.get(1));
       		assertEquals("\\end{block}", res.get(2));
	    }

            @Test void alertWithCaption()
    {
	var res = m.parse(List.of(
				      "> [!] Заголовок",
				      "> Текст"
				      ));
	assertNotNull(res);
	assertEquals(3, res.size());
	assertEquals("\\begin{alertblock}{Заголовок}", res.get(0));
	assertEquals("Текст", res.get(1));
       		assertEquals("\\end{alertblock}", res.get(2));
	    }

    @Test void complexBlocks()
    {
	var res = m.parse(List.of(
				      "> [||]",
				      ">> [49%]",
				      ">>> [!] Заголовок",
				      ">>> Текст"
				      ));
	assertNotNull(res);
	assertEquals(8, res.size());
	assertEquals("\\begin{columns}[t]", res.get(0));
	assertEquals("\\begin{column}{0.49\\textwidth}", res.get(1));
	assertEquals("\\begin{alertblock}{Заголовок}", res.get(2));
	assertEquals("Текст", res.get(3));
	assertEquals("\\end{alertblock}", res.get(4));
		assertEquals("", res.get(5));
	assertEquals("\\end{column}", res.get(6));
	assertEquals("\\end{columns}", res.get(7));
    }





    

    @BeforeEach void createMarkdown()
    {
    m = new Markdown();
    }

	@AfterEach void destroyMarkdown()
    {
	m = null;
    }
}
