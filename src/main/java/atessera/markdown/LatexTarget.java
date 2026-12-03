// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown;

import java.util.*;
import java.util.stream.*;
import org.commonmark.parser.*;
import org.commonmark.parser.block.*;
import org.commonmark.parser.beta.*;

import atessera.markdown.tex.*;
import atessera.markdown.parsers.*;
import atessera.markdown.linkprocs.*;
import atessera.markdown.renderers.*;
import atessera.markdown.blocks.*;

import static atessera.util.LatexUtils.*;

public class LatexTarget extends RenderersBase
{
    public enum Features {ADV_IMAGE, CITE, LABEL, REFERENCES, MATH, SILENT_BIB_ITEMS};

    public final Parser parser;
    public final org.commonmark.renderer.Renderer renderer;
    private final Set<Features> features;
    private final Map<String, String> biblio = new HashMap<>();

    public LatexTarget(Set<Features> features)
    {
	final var p = new Parser.Builder();
	if (features.contains(Features.ADV_IMAGE))
	    p.customBlockParserFactory(new AdvImageBlockParser.Factory());
	if (features.contains(Features.LABEL))
	    p.customBlockParserFactory(new LabelParserFactory());
	if (features.contains(Features.MATH))
	{
	    p.linkProcessor(new MathLinkProcessor());
	    p.customBlockParserFactory(new MathBlockParser.Factory());
	}
	if (features.contains(Features.REFERENCES))
	    p.linkProcessor(new RefLinkProcessor());
	if (features.contains(Features.CITE))
	{
	    p.linkProcessor(new CiteLinkProcessor());
	    p.customBlockParserFactory(new BibItemParserFactory());
	}
	p.inlineParserFactory(c -> new atessera.markdown.inline.InlineParserImpl(c, false));
	p.customBlockParserFactory(new HeadingNoteParserFactory());
	this.parser = p.build();
	this.renderer = new TexRenderer.Builder()
	.nodeRendererFactory(c -> new TexNodeRenderer(this, c, features.contains(Features.SILENT_BIB_ITEMS)))
	.build();
	
	this.features = features;
    }

    public LatexTarget(List<BlockParserFactory> blockFactories, List<LinkProcessor> linkProcs, boolean silentBibItems)
    {
	final var p = new Parser.Builder();
	for(var f: blockFactories)
	    p.customBlockParserFactory(f);
	for(var pr: linkProcs)
	    p.linkProcessor(pr);
		p.inlineParserFactory(c -> new atessera.markdown.inline.InlineParserImpl(c, false));
	this.parser = p.build();
	this.renderer = new TexRenderer.Builder()
	.nodeRendererFactory(c -> new TexNodeRenderer(this, c, silentBibItems))
	.build();
	this.features = EnumSet.noneOf(Features.class);
    }


    public LatexTarget()
    {
	this(EnumSet.noneOf(Features.class));
    }

            @Override public String renderBegin(MultiBlock block)
    {
	if (block.isFigure())
	    return "\\begin{figure}[h]\n\\begin{center}\n";
	if (block.isColumns())
	    return "\\begin{columns}[t]\n";
		if (block.isAlert())
		    return "\\begin{alertblock}{" + parse(block.getCaption()).trim() + "}\n";
		if (block.isExample())
		    return "\\begin{exampleblock}{" + parse(block.getCaption()).trim() + "}\n";
		final int width = block.getColWidth();
		if (width > 0)
		    		    	return "\\begin{column}{0." + width + "\\textwidth}\n";
		return "\\begin{block}{" + parse(block.getCaption()).trim() + "}\n";
    }
    
    @Override public String renderEnd(MultiBlock block)
    {
	if (block.isFigure())
		    return "\\end{center}\n\\end{figure}\n";
	if (block.isColumns())
	    return "\\end{columns}\n";
	if (block.isAlert())
	    	return "\\end{alertblock}\n\n";
		if (block.isExample())
	    	return "\\end{exampleblock}\n\n";
			final int width = block.getColWidth();
		if (width > 0)
		    		    	return "\\end{column}\n";
	return "\\end{block}\n\n";
    }

                        @Override public String renderBegin(HeadingNote note)
    {
	switch(note.getType())
	{
	case CENTER:
	    return "\\begin{center}\n\\section*{";
	default:
	    	return "";
	}
    }
    
    @Override public String renderEnd(HeadingNote note)
    {
	switch(note.getType())
	{
	case CENTER:
	    return "}\n\\end{center}\n\n";
	default:
		return "";
	}
    }



    

            @Override public String renderBegin(BibItem bibItem)
    {
	return "\\bibitem{" + escapeRelaxed(bibItem.getLabel()) + "}\n";
    }
    
    @Override public String renderEnd(BibItem bibItem)
    {
		return "\n";
    }


    @Override public String renderHeadingOpening(int level)
    {
	switch(level)
	{
	case 1:
	    return "\\section{";
	case 2:
	    	    return "\\subsection{";
	case 3:
	    	    return "\\subsubsection{";
	}
	return "{";
    }

        @Override public String renderHeadingClosing()
    {
	return "}\n\n";
    }

    public String parse(String text)
    {
		final var doc = parser.parse(text);
	final var b = new StringBuilder();
	renderer.render(doc, b);
	return new String(b);
    }

    public List<String> parse(List<String> text)
    {
	final var t = text.stream().collect(Collectors.joining("\n")) + "\n";
	return Arrays.asList(parse(t).split("\n"));
    }
    }
