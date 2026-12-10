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

public class MultiBlockParserTest
{
    private Parser p = null;
    
    @Test void plain()
    {
	final var r = p.parse(
		"> Note!\n" +
		"> It's interesting, but a bit funny. \n"
		);
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(MultiBlock.class, c.getClass());
	final var b = (MultiBlock)c;
	assertEquals("Note!", b.getCaption());
	var cc = b.getFirstChild();
	assertEquals(Paragraph.class, cc.getClass());
	var ccc = cc.getFirstChild();
	assertNotNull(ccc);
	assertEquals(Text.class, ccc.getClass());
	assertEquals("It's interesting, but a bit funny.", ((Text)ccc).getLiteral());
	ccc = ccc.getNext();
	assertNull(ccc);
	cc = cc.getNext();
	assertNull(cc);
	c = c.getNext();
	assertNull(c);
    }

        @Test void emptyCaption()
    {
	final var r = p.parse(
		">\n" +
		"> It's interesting, but a bit funny. \n"
		);
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(MultiBlock.class, c.getClass());
	final var b = (MultiBlock)c;
	assertTrue(b.getCaption().isEmpty());
	var cc = b.getFirstChild();
	assertEquals(Paragraph.class, cc.getClass());
	var ccc = cc.getFirstChild();
	assertNotNull(ccc);
	assertEquals(Text.class, ccc.getClass());
	assertEquals("It's interesting, but a bit funny.", ((Text)ccc).getLiteral());
	ccc = ccc.getNext();
	assertNull(ccc);
	cc = cc.getNext();
	assertNull(cc);
	c = c.getNext();
	assertNull(c);
    }


@Test void twoLevels()
    {
	final var r = p.parse(
		"> Note 1!\n" +
				">> Note 2!\n" +
		">> It's interesting, but a bit funny. \n"
		);
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(MultiBlock.class, c.getClass());
var b = (MultiBlock)c;
	assertEquals("Note 1!", b.getCaption());
	var cc = b.getFirstChild();
	assertNotNull(cc);
	assertEquals(MultiBlock.class, cc.getClass());
b = (MultiBlock)cc;
	assertEquals("Note 2!", b.getCaption());
	var ccc = cc.getFirstChild();
	assertNotNull(ccc);
		assertEquals(Paragraph.class, ccc.getClass());
	var cccc = ccc.getFirstChild();
	assertNotNull(cccc);
	assertEquals(Text.class, cccc.getClass());
	assertEquals("It's interesting, but a bit funny.", ((Text)cccc).getLiteral());
	cccc = cccc.getNext();
	assertNull(cccc);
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
.customBlockParserFactory(new MultiBlockParserFactory())
.build();

    }

    @Test void alert()
    {
	final var r = p.parse(
		"> [!] Note!\n" +
		"> It's interesting, but a bit funny. \n"
		);
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(MultiBlock.class, c.getClass());
	final var b = (MultiBlock)c;
       		assertEquals("[!]", b.getType());
		assertTrue(b.isAlert());
	assertEquals("Note!", b.getCaption());
	var cc = b.getFirstChild();
	assertEquals(Paragraph.class, cc.getClass());
	var ccc = cc.getFirstChild();
	assertNotNull(ccc);
	assertEquals(Text.class, ccc.getClass());
	assertEquals("It's interesting, but a bit funny.", ((Text)ccc).getLiteral());
	ccc = ccc.getNext();
	assertNull(ccc);
	cc = cc.getNext();
	assertNull(cc);
	c = c.getNext();
	assertNull(c);
    }

        @Test void cols()
    {
	final var r = p.parse(
		"> [||]\n" +
		">> [|49%]\n" +
	       ">> First column\n" +
		">\n" +
		">> [|49%]\n" +
		">> Second column\n"
		);
	assertNotNull(r);
	var c = r.getFirstChild();
	assertNotNull(c);
	assertEquals(MultiBlock.class, c.getClass());
var b = (MultiBlock)c;
       		assertEquals("[||]", b.getType());
		assertTrue(b.isColumns());
		assertTrue(b.getCaption().isEmpty());
		int count = 0;
		for(var cc = b.getFirstChild();cc != null;cc = cc.getNext())
		{
		    assertEquals(MultiBlock.class, cc.getClass());
		    b = (MultiBlock)cc;
		    assertEquals("[|49%]", b.getType());
		    assertTrue(b.getCaption().isEmpty());
		    var ccc = cc.getFirstChild();
		    assertNotNull(ccc);
		    assertEquals(Paragraph.class, ccc.getClass());
		    var cccc = ccc.getFirstChild();
		    assertNotNull(cccc);
		    assertEquals(Text.class, cccc.getClass());
		    if (count == 0)
			assertEquals("First column", ((Text)cccc).getLiteral()); else
			assertEquals("Second column", ((Text)cccc).getLiteral());
		    cccc = cccc.getNext();
		    assertNull(cccc);
		    ccc = ccc.getNext();
		    assertNull(ccc);
		    count++;
		}
		assertEquals(2, count);
	c = c.getNext();
	assertNull(c);
    }
}
