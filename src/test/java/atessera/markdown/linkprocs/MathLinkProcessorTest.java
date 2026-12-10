// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.linkprocs;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.commonmark.node.*;
import org.commonmark.parser.*;
import atessera.markdown.*;

import static java.util.Objects.*;

public class MathLinkProcessorTest
{
    private Parser p = null;

    @Test void plain()
    {
	final var r = p.parse(
			      "[$x_i]"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(Paragraph.class, c.getClass());
	final var cc = c.getFirstChild();
	assertNotNull(cc);
	assertEquals(MathDefinition.class, cc.getClass());
	final var m = (MathDefinition)cc;
	assertEquals("x_i", m.getText());
    }

        @Test void escapingAndBrackets()
    {
	final var r = p.parse(
			      "[$\\[x_i\\](){}]"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(Paragraph.class, c.getClass());
	final var cc = c.getFirstChild();
	assertNotNull(cc);
	assertEquals(MathDefinition.class, cc.getClass());
	final var m = (MathDefinition)cc;
	assertEquals("[x_i](){}", m.getText());
    }

            @Test void backslash()
    {
	final var r = p.parse(
			      "[$\\sum x_i]"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(Paragraph.class, c.getClass());
	final var cc = c.getFirstChild();
	assertNotNull(cc);
	assertEquals(MathDefinition.class, cc.getClass());
	final var m = (MathDefinition)cc;
	assertEquals("\\sum x_i", m.getText());
    }

                @Test void doubleBackslash()
    {
	final var r = p.parse(
			      "[$\\\\sum x_i]"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(Paragraph.class, c.getClass());
	final var cc = c.getFirstChild();
	assertNotNull(cc);
	assertEquals(MathDefinition.class, cc.getClass());
	final var m = (MathDefinition)cc;
	assertEquals("\\\\sum x_i", m.getText());
    }

                    @Test void noMarkdownParsing()
    {
	final var r = p.parse(
			      "[$word **word** *word* ```word``` __word__ _word_ \\[word\\](addr) $$$]"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(Paragraph.class, c.getClass());
	final var cc = c.getFirstChild();
	assertNotNull(cc);
	assertEquals(MathDefinition.class, cc.getClass());
	final var m = (MathDefinition)cc;
	assertEquals("word **word** *word* ```word``` __word__ _word_ [word](addr) $$$", m.getText());
    }

    @BeforeEach void createParser()
    {
	p = new Parser.Builder()
	.linkProcessor(new MathLinkProcessor())
	.build();
    }
}
