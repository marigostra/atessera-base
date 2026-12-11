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

public class LatexTranslatingTest
{
    private Markdown m = null;

        @Test void verySimple()
    {
	assertEquals("123", m.parse("123").trim());
	assertEquals("Project <<Alpha Tessera>>", m.parse("Project <<Alpha Tessera>>").trim());
    }

        @Test void nbspSimple()
    {
	final var res = m.parse("Это всё будет в~будущем.");
	assertEquals("Это всё будет в~будущем.", res.trim());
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



    @Test void label()
    {
	final var res = m.parse("@@ Proba @@");
	assertEquals("\\label{Proba}", res.trim());
    }


            @Test public void SimpleCodeInline()
    {
	assertEquals("{\\ttfamily monospaced}", m.parse("```monospaced```").trim());
	assertEquals("Переменная {\\ttfamily \\$PATH}", m.parse("Переменная ```$PATH```").trim());
 assertEquals("Каталог {\\ttfamily \\textasciitilde{}/.ssh}", m.parse("Каталог ```~/.ssh```").trim());
  assertEquals("Ключ {\\ttfamily {-}{-}help}", m.parse("Ключ ```--help```").trim());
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




    

    @BeforeEach void createMarkdown()
    {
    m = new Markdown();
    }

	@AfterEach void destroyMarkdown()
    {
	m = null;
    }
}
