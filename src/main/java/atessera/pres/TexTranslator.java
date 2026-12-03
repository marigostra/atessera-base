// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.pres;

import java.util.*;
import java.io.*;

import atessera.templ.*;
import atessera.markup.*;
import atessera.json.*;

import static java.util.Objects.*;
import static java.util.stream.Collectors.*;

public final class TexTranslator
{
    final Markdown markdown = new Markdown();
    final EngineFactory engineFactory;
    final PresentationContent pr;
    final String footline;

    public TexTranslator(EngineFactory engineFactory, PresentationContent pr, String footline)
    {
	this.engineFactory = requireNonNull(engineFactory, "engineFactory can't be null");
	this.pr = requireNonNull(pr, "pr can't be null");
	this.footline = requireNonNull(footline, "footline can't be null");
    }

    public List<String> translate()
    {
	final var t = new PresentationTemplate(engineFactory, s -> SmartLines.parse(s).stream()
					       .map(ss -> markdown.parse(ss).trim())
					       .collect(joining("\\\\")));
	t.setHeader(pr);
	t.setFootline(footline);
	t.setFrames(translateFrames());
	final StringWriter w = new StringWriter();
	t.render(w );
	return Arrays.asList(w.toString().split("\n", -1));
    }

    List<PresentationTemplate.Frame> translateFrames()
    {
	if (pr.getFrames() == null)
	    return Collections.emptyList();
	return pr.getFrames().stream()
	.map(fr -> {
		switch(requireNonNullElse(fr.getType(), PresentationContent.FrameType.MARKDOWN))
		{
		case MARKDOWN:
		    return new PresentationTemplate.Frame(PresentationTemplate.Frame.Type.REGULAR,
							  fr.getTitle(), fr.getSubtitle(),
							  markdown.parse(requireNonNullElse(fr.getSource(), Collections.emptyList())));
		case LATEX:
		    return new PresentationTemplate.Frame((fr.getTitle() == null && fr.getSubtitle() == null) ? PresentationTemplate.Frame.Type.PLAIN: PresentationTemplate.Frame.Type.REGULAR,
							  fr.getTitle(), fr.getSubtitle(),
							  requireNonNullElse(fr.getSource(), Collections.emptyList()));
		case LISTING:
		    return new PresentationTemplate.Frame(PresentationTemplate.Frame.Type.LISTING,
							  fr.getTitle(), fr.getSubtitle(),
							  requireNonNullElse(fr.getSource(), Collections.emptyList()));
		case EQUATION:
		case METAPOST:
		case PLANTUML:
		case GNUPLOT:
		case GRAPHVIZ_DOT:
		    return new PresentationTemplate.Frame(PresentationTemplate.Frame.Type.FIGURE, 
							  fr.getTitle(), fr.getSubtitle(),
							  fr.getId() + ".pdf");
		}
		return new PresentationTemplate.Frame(null, null, null, "");
	    })
	.toList();
    }

    public List<String> getReferencedImages()
    {
	return Collections.unmodifiableList(markdown.referencedImages);
    }

    /*
    Frame translateListingFrame(PresentationContent.Frame frame, int index)
    {
	if (frame.getSource() == null || frame.getSource().isEmpty())
	    return new Frame("TEXT", "\n\n", "");
	return new Frame("LISTING", listings.get(Integer.valueOf(index)), "", frame.getLabel(),
			 frame.getTitle(), frame.getSubtitle(), frame.getListingLang());
    }


    Frame translateEquationFrame(PresentationContent.Frame frame, int index)
    {
	if (frame.getSource() == null || frame.getSource().isEmpty())
	    return new Frame("TEXT", "\n\n", "");
	return new Frame("EQUATION",
			 frame.getSource().stream()
			 .map(s -> s.trim())
			 .filter(s -> !s.isEmpty())
			 .collect(joining("\n")), "",
			 frame.getLabel(), frame.getTitle(), frame.getSubtitle(), null);
    }
    */
}
