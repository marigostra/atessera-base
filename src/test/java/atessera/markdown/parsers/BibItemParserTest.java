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

public class BibItemParserTest
{
    private Parser p = null;

    @Test void plain()
    {
	final var r = p.parse(
			      "*** [#torvalds] You know who"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(BibItem.class, c.getClass());
	final var b = (BibItem)c;
	assertEquals("torvalds", b.getLabel());
	var cc = b.getFirstChild();
	assertEquals(Paragraph.class, cc.getClass());
	var ccc = cc.getFirstChild();
	assertNotNull(ccc);
	assertEquals(Text.class, ccc.getClass());
	assertEquals("You know who", ((Text)ccc).getLiteral());
	ccc = ccc.getNext();
	assertNull(ccc);
	cc = cc.getNext();
	assertNull(cc);
	c = c.getNext();
	assertNull(c);
    }

    @Test void multiline()
    {
	final var r = p.parse(
			      "*** [#linux] You know who\n" +
			      "    and a lot of other developers"
			      );
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(BibItem.class, c.getClass());
	final var b = (BibItem)c;
	assertEquals("linux", b.getLabel());
	var cc = b.getFirstChild();
	assertEquals(Paragraph.class, cc.getClass());
	var ccc = cc.getFirstChild();
	assertNotNull(ccc);
	assertEquals(Text.class, ccc.getClass());
	assertEquals("You know who", ((Text)ccc).getLiteral());
	ccc = ccc.getNext();
	assertEquals(SoftLineBreak.class, ccc.getClass());
	ccc = ccc.getNext();
	assertEquals(Text.class, ccc.getClass());
	assertEquals("and a lot of other developers", ((Text)ccc).getLiteral());
	ccc = ccc.getNext();
	assertNull(ccc);
	cc = cc.getNext();
	assertNull(cc);
	c = c.getNext();
	assertNull(c);
    }

    @BeforeEach void createParser()
    {
	p = new Parser.Builder()
	.customBlockParserFactory(new BibItemParserFactory())
	.build();
    }
}
