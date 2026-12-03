// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.linkprocs;

import java.util.function.*;

import org.commonmark.node.*;
import org.commonmark.parser.*;
import org.commonmark.parser.beta.*;

import atessera.markdown.*;
import atessera.markdown.node.*;

import static java.util.Objects.*;

public class FootnoteLinkProcessor implements LinkProcessor
{
    final Function<String, Node> parser;

    public FootnoteLinkProcessor(Function<String, Node> parser)
    {
	this.parser = requireNonNull(parser, "parser can't be null");
    }

    
    @Override public LinkResult process(LinkInfo linkInfo, Scanner scanner, InlineParserContext context)
    {
        if (linkInfo.destination() != null || linkInfo.label() != null)
            return LinkResult.none();
        final var text = linkInfo.text();
        if (!text.startsWith("^"))
            return LinkResult.none();
	        final var position = linkInfo.afterTextBracket();
		final var child = parser.apply(text.substring(1));
		final var res = new Footnote();
		res.appendChild(child);
        return LinkResult.replaceWith(res, position);
    }
}
