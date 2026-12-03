// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.parsers;

import java.util.*;

import org.commonmark.node.*;
import org.commonmark.parser.block.*;
import org.commonmark.text.Characters;
import atessera.markdown.blocks.*;

public class  HeadingNoteParser extends AbstractBlockParser
{
    private final HeadingNote note;

    public HeadingNoteParser(HeadingNote note)
    {
        this.note = note;
    }

    @Override public BlockContinue tryContinue(ParserState parserState)
    {
        if (parserState.isBlank() || parserState.getIndent() < 4)
	                return BlockContinue.none();
	    return BlockContinue.atIndex(parserState.getNextNonSpaceIndex());
    }

    @Override public List<DefinitionMap<?>> getDefinitions()
    {
        return Collections.emptyList();
    }

    @Override public HeadingNote getBlock()
    {
        return note;
    }

    @Override public boolean isContainer()
    {
        return note.getType() != HeadingNote.Type.NEW_PAGE;
    }
    
    @Override public boolean canContain(Block child)
    {
	//FIXME: Only paragraphs
        return child instanceof Paragraph;
    }
}
