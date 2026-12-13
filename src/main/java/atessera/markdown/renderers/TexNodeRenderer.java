// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.renderers;

import java.util.*;

import org.commonmark.node.*;
import org.commonmark.renderer.*;

import atessera.markdown.*;
import atessera.markdown.tex.*;
import atessera.markdown.blocks.*;
import atessera.markdown.node.*;

public class TexNodeRenderer implements NodeRenderer
{
    final Renderers renderers;
    final TexNodeRendererContext context;
    final TexWriter writer;
    final boolean silentBibItems;
	
    public TexNodeRenderer(Renderers renderers, TexNodeRendererContext context, boolean silentBibItems)
    {
	this.renderers = renderers;
	this.context = context;
	this.writer = context.getWriter();
	this.silentBibItems = silentBibItems;
    }
	
    @Override public void render(Node node)
    {
	if (node instanceof Heading h)
	{
	    writer.write(renderers.renderHeadingOpening(h.getLevel()));
	    renderChildren(h);
	    writer.write(renderers.renderHeadingClosing());
	}
	if (node instanceof MultiBlock b)
	{
	    writer.write(renderers.renderBegin(b));
	    renderChildren(b);
	    writer.write(renderers.renderEnd(b));
	}
	if (!silentBibItems && node instanceof BibItem bibItem)
	{
	    writer.write(renderers.renderBegin(bibItem));
	    renderChildren(bibItem);
	    writer.write(renderers.renderEnd(bibItem));
	}
	if (node instanceof HeadingNote note)
	{
	    writer.write(renderers.renderBegin(note));
	    renderChildren(note);
	    writer.write(renderers.renderEnd(note));
	}
	if (node instanceof MathDefinition math)
	    writer.write(renderers.render(math));
		if (node instanceof PlainString plainString)
		    writer.write(renderers.render(plainString));
	if (node instanceof MathBlock math)
	    writer.write(renderers.render(math));
	if (node instanceof Label label)
	    writer.write(renderers.render(label));
	if (node instanceof Reference ref)
	    writer.write(renderers.render(ref));
		if (node instanceof CiteReference ref)
	    writer.write(renderers.render(ref));
    }
    
        @Override public Set<Class<? extends Node>> getNodeTypes()
    {
	return new HashSet<>(Arrays.asList(
					   Heading.class,
					   HeadingNote.class,
					   BibItem.class,					   
					   CiteReference.class,
					   PlainString.class,
					   Reference.class,
					   MultiBlock.class,
					   MathDefinition.class,
					   MathBlock.class,
					   Label.class));
    }

    private void renderChildren(Node node)
    {
	for(Node n = node.getFirstChild();n != null; n = n.getNext())
	    context.render(n);
    }
}
