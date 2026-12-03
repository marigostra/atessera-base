// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.parsers;

import java.util.*;
import java.util.regex.*;

import org.commonmark.node.*;
import org.commonmark.parser.block.*;
import org.commonmark.text.Characters;
import atessera.markdown.blocks.*;

import static java.util.Objects.*;

public final class HeadingNoteParserFactory implements BlockParserFactory
{
static private final Pattern
    PAT_HEADING_NOTE = Pattern.compile("^\\*\\*\\*\\s+(#{1,3})?"),
        PAT_NEW_PAGE = Pattern.compile("^\\*\\*\\*\\s+---\\s+\\*\\*\\*\\s*$");
    
        @Override public BlockStart tryStart(ParserState state, MatchedBlockParser matchedBlockParser)
    {
	if (state.getIndent() > 0 || state.getIndex() > 0)
                return BlockStart.none();
            var content = state.getLine().getContent();
	    	    var m = PAT_NEW_PAGE.matcher(content);
		    if (m.find())
				    return BlockStart.of(new HeadingNoteParser(new HeadingNote(HeadingNote.Type.NEW_PAGE)))
				    .atIndex(content.length());
m = PAT_HEADING_NOTE.matcher(content);
	    if (!m.find())
                return BlockStart.none();
	    final HeadingNote.Type type;
	    if (m.group(1) != null)
	    {
		switch(m.group(1).length())
		{
		case 1:
		    type = HeadingNote.Type.LEVEL1;
		    break;
		    		case 2:
		    type = HeadingNote.Type.LEVEL2;
		    break;
		    		    		case 3:
		    type = HeadingNote.Type.LEVEL3;
		    break;
		default:
		    throw new IllegalStateException("Illegal heading note format: " + content);
		}
	    } else
		type = HeadingNote.Type.CENTER;
	    return BlockStart.of(new HeadingNoteParser(new HeadingNote(type)))
	    .atIndex(m.end(0));
            }
    }
