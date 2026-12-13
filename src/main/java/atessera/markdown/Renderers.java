// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown;

import atessera.markdown.blocks.*;
import atessera.markdown.node.*;

public interface Renderers
{
    String render(AdvImageDefinition advImage);
    String render(CiteReference citeRef);
    String render(MathDefinition math);
    String render(MathBlock math);
    String render(PlainString plainString);
    String renderHeadingOpening(int level);
    String renderHeadingClosing();
    String render(Label label);
    String render(Reference ref);
    String renderBegin(MultiBlock block);
    String renderEnd(MultiBlock block);
        String renderBegin(BibItem bibItem);
    String renderEnd(BibItem bibItem);
            String renderBegin(HeadingNote note);
    String renderEnd(HeadingNote note);
}
