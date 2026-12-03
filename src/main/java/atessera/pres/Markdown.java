// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.pres;

import java.util.*;

import org.commonmark.node.*;

import atessera.markdown.*;
import atessera.markdown.blocks.*;
import atessera.markdown.parsers.*;
import atessera.markdown.linkprocs.*;

import static java.util.Objects.*;
import static java.util.stream.Collectors.*;
import static atessera.util.LatexUtils.*;

public final class Markdown extends LatexTarget
{
    final List<String> referencedImages = new ArrayList<String>();
    
    public Markdown()
    {
	super(List.of(
		      new MultiBlockParserFactory(),
		      new MathBlockParser.Factory()
		      ),
	      List.of(
		      new MathLinkProcessor(),
		      new RefLinkProcessor()
		      ), true);
    }
    
    @Override public String render(CiteReference citeRef) {
	return "\\cite{" + escapeRelaxed(citeRef.getRef() )+ "}";
    }
    
    @Override public String render(Label label)
    {
	return "\\label{" + escapeRelaxed(label.getLabel()) + "}\n\n";
    }
    
    @Override public String render(MathDefinition math)
    {
	return "$" + math.getText() + "$";
    }
    
    @Override public String render(MathBlockDefinition math)
    {
	switch(math.getType())
	{
	case REGULAR:
	    return "$$" + math.getText() + "$$\n\n";
	case EQUATION:
	    if (math.getLabel() != null)
		return "\\begin{equation}\n\\label{" + escapeRelaxed(math.getLabel()) + "}\n" + math.getText() + "\n\\end{equation}\n\n";else
		return "\\begin{equation}\n" + math.getText() + "\n\\end{equation}\n\n";
	default:
	    throw new IllegalArgumentException("Unknown math block type: " + math.getType().toString());
	}
    }
    
    @Override public String render(Reference ref)
    {
	switch(ref.getType())
	{
	case REGULAR:
	    return "\\ref{" + escapeRelaxed(ref.getRef()) + "}";
	case PAGE:
	    return "\\pageref{" + escapeRelaxed(ref.getRef()) + "}";
	default:
	    throw new IllegalArgumentException("Unknown reference type: " + ref.getType().toString());
	}
    }
    
    @Override public String renderHeadingOpening(int level)
    {
	switch(level)
	{
	case 1:
	    return "\\needspace{6cm}\n\\chapter{";
	case 2:
	    return "\\needspace{3cm}\n\\section{";
	case 3:
	    return "\\needspace{3cm}\n\\subsection{";
	case 4:
	    return "\\subsubsection{";
	}
	return "{";
    }

    private void collectImages(Node node)
    {
		new EnumNodes(p -> {
		if (p instanceof Image image)
		{
		    final var dest = image.getDestination();
		    final var destUpper = dest.toUpperCase();
		    if (destUpper.endsWith(".PNG") || destUpper.endsWith(".JPG"))
		    {
			referencedImages.add(dest);
			image.setDestination(dest.substring(0, dest.length() - 4));
		    }
		}
	}).enumerate(node);
    }

    @Override public List<String> parse(List<String> source)
    {
	final var doc = parser.parse(source.stream().collect(joining("\n")));
	collectImages(doc);
	final var b = new StringBuilder();
	renderer.render(doc, b);
	return Arrays.asList(new String(b).split("\n"));
    }

        @Override public String parse(String source)
    {
	final var doc = parser.parse(source);
	collectImages(doc);
	final var b = new StringBuilder();
	renderer.render(doc, b);
	return new String(b);
    }

    
}
