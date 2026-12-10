// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.parsers;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.commonmark.node.*;
import org.commonmark.parser.*;
import atessera.markdown.blocks.*;

import static java.util.Objects.*;

public class HeadingNoteParserTest
{
    private Parser p = null;

    @Test void newPage()
    {
	final var r = p.parse(
			      "*** --- ***"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(HeadingNote.class, c.getClass());
	final var b = (HeadingNote)c;
	assertEquals(HeadingNote.Type.NEW_PAGE, b.getType());
    }

        @Test void center()
    {
	final var r = p.parse(
			      "*** Предисловие"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(HeadingNote.class, c.getClass());
	final var b = (HeadingNote)c;
	assertEquals(HeadingNote.Type.CENTER, b.getType());
	final var cc = c.getFirstChild();
	assertEquals(Paragraph.class, cc.getClass());
	final var ccc = cc.getFirstChild();
	assertEquals(Text.class, ccc.getClass());
	assertEquals("Предисловие", ((Text)ccc).getLiteral());
    }

            @Test void heading()
    {
	final var r = p.parse(
			      "*** # Введение"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(HeadingNote.class, c.getClass());
	final var b = (HeadingNote)c;
	assertEquals(HeadingNote.Type.LEVEL1, b.getType());
	final var cc = c.getFirstChild();
	assertEquals(Paragraph.class, cc.getClass());
	final var ccc = cc.getFirstChild();
	assertEquals(Text.class, ccc.getClass());
	assertEquals("Введение", ((Text)ccc).getLiteral());
    }



    @BeforeEach void createParser()
    {
	p = new Parser.Builder()
	.customBlockParserFactory(new HeadingNoteParserFactory())
	.build();
    }
}
