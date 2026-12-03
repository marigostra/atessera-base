// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.templ;

import java.util.*;
import java.util.function.*;
import java.io.*;
import lombok.*;

import org.apache.velocity.*;
import org.apache.velocity.exception.*;
import atessera.json.*;

import static java.util.Objects.*;
import static java.util.stream.Collectors.*;
import static atessera.util.LatexUtils.*;

/**
 * Velocity template for generating LaTeX Beamer source of a presentation.
 *
 * <p>This class populates the {@code presentation.vm} template with
 * metadata (title, authors, date) and slide frames, producing a compilable
 * LaTeX Beamer document.</p>
 *
 * <p>You can provide a function to transform header strings  (including frame titles) to proper TeX markup with needed features.  By default this class performs relaxed TeX escaping preserving {@code ~} , {@code <} and {@code >}.</p>
 *
 * <p>Typical usage:</p>
 *
 * <pre>{@code
 * PresentationTemplate t = new PresentationTemplate(factory);
 * t.setHeader(presentationContent);
 * t.setFrames(frames);
 * List<String> latexSource = t.renderToStringList();
 * }</pre>
 *
 * @see Base
 * @see PresentationContent
 */
public final class PresentationTemplate extends Base
{
    /** The function to generate proper TeX markup*/
    private final Function<String, String> markup;

    /**
     * Constructs a new presentation template.
     *
     * @param engineFactory the factory for obtaining a Velocity engine, must not be {@code null}
     * @param markup Functional interface to generate TeX markup for strings in the header, frame titles etc,  must not be {@code null}
     * @throws ResourceNotFoundException if {@code presentation.vm} cannot
     *         be loaded
     */
    public PresentationTemplate(EngineFactory engineFactory, Function<String, String> markup)
    {
	super(engineFactory, "presentation.vm");
	this.markup = requireNonNull(markup, "markup can't be null");
    }

        /**
     * Constructs a new presentation template with simple TeX escaping of header strings.
     *
     * @param engineFactory the factory for obtaining a Velocity engine, must not be {@code null}
     * @throws ResourceNotFoundException if {@code presentation.vm} cannot
     *         be loaded
     */
    public PresentationTemplate(EngineFactory engineFactory)
    {
	this(engineFactory, s -> escapeRelaxed(s));
    }


    /**
     * Sets the presentation metadata from a {@link PresentationContent}
     * object.
     *
     * <p>Populates template variables: {@code TITLE}, {@code AUTHORS},
     * {@code DATE}, and {@code FOOTLINE}.</p>
     *
     * @param c the presentation metadata; must not be {@code null}
     */
    public void setHeader(PresentationContent c)
    {
	context.put("TITLE", markup.apply(requireNonNullElse(c.getTitle(), "")));
		context.put("AUTHORS", markup.apply(requireNonNullElse(c.getAuthors(), "")));
		context.put("INSTITUTE", markup.apply(requireNonNullElse(c.getInstitute(), "")));
				context.put("DATE", markup.apply(requireNonNullElse(c.getDate(), "")));
    }

        /**
     * Sets the footline note.
     *
     * @param footline the footline line; must not be {@code null}
     */
    public void setFootline(String footline)
    {
	context.put("FOOTLINE", markup.apply(footline));
    }

    /**
     * Sets the frames (slides) of the presentation.
     *
     * @param frames the list of frames; must not be {@code null}
     */
    public void setFrames(List<Frame> frames)
    {
	context.put("FRAMES", requireNonNull(frames, "frames can't be null").stream()
		    .map(f -> new Frame(f.rawType, markup.apply(f.title), markup.apply(f.subtitle), f.text)).toList());
    }

    /**
     * Represents a single frame (slide) within a presentation.
     *
     * <p>Each frame has a type ({@code REGULAR} {@code FIGURE}, {@code LISTING} or {@code PLAIN}), a
     * title, a subtitle, and body text.</p>
     */
    @Data
    static public final class Frame
    {
	/** Enumerates the possible frame types. */
	public enum Type
	{
	    /** A regular content slide. */
	    REGULAR,
	    /** A slide containing a figure. */
	    FIGURE,
	    /** A slide with a program listing*/
	    LISTING,
	    /** A slide without  default layout (title and subtitle), suits well for a closing slide etc */
	    PLAIN
	};

	final Type rawType;
	final String type, title, subtitle, text;

	/**
	 * Constructs a frame from a list of text lines.
	 *
	 * @param type     the frame type; must not be {@code null}
	 * @param title    the frame title; will be escaped (may be
	 *                 {@code null})
	 * @param subtitle the frame subtitle; will be escaped (may be
	 *                 {@code null})
	 * @param text     the frame body as a list of lines; may be
	 *                 {@code null} or empty
	 */
	public Frame(Type type, String title, String subtitle, List<String> text)
	{
	    this.rawType = requireNonNull(type, "type can't be null");
	    this.type = requireNonNull(type, "type can't be null").toString();
	    this.title = requireNonNullElse(title, "");
	    	    this.subtitle = requireNonNullElse(subtitle, "");
		    final List<String> t = requireNonNullElse(text, Collections.emptyList());
		    this.text = t.stream().collect(joining("\n"));
	}

	/**
	 * Constructs a frame from a single text string.
	 *
	 * @param type     the frame type; must not be {@code null}
	 * @param title    the frame title; will be escaped (may be
	 *                 {@code null})
	 * @param subtitle the frame subtitle; will be escaped (may be
	 *                 {@code null})
	 * @param text     the frame body as a single string; may be
	 *                 {@code null}
	 */
	public Frame(Type type, String title, String subtitle, String text)
	{
	    	    this.rawType = requireNonNull(type, "type can't be null");
	    this.type = requireNonNull(type, "type can't be null").toString();
	    this.title = requireNonNullElse(title, "");
	    	    this.subtitle = requireNonNullElse(subtitle, "");
		    this.text = requireNonNullElse(text, "");
	}
    }
}
