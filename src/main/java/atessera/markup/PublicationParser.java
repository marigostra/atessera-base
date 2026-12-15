// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import java.util.*;
import java.util.regex.*;

import atessera.json.*;

import static java.util.Objects.*;
import static atessera.json.PublicationContent.*;

/**
 * Parses Alpha Tessera publication files into {@link PublicationContent}.
 * <p>
 * A publication file consists of optional global headers followed by body
 * content. The body is implicitly Markdown. Non-Markdown sections are
 * inserted into this implicit Markdown stream as explicit blocks delimited
 * by {@code SECTION BEGIN} and {@code SECTION END}.
 *
 * <h2>File format example</h2>
 * <pre>{@code
 * TYPE PAPER
 * OUTPUT paper.pdf
 * TITLE My Publication
 * SUBTITLE An Optional Subtitle
 * AUTHORS John Doe, Jane Roe
 * DATE 2025-01-15
 * LOCATION Tomsk
 *
 * Introductory Markdown text.
 *
 * SECTION BEGIN LATEX
 * LABEL sec:latex
 * \section{Introduction}
 * \begin{itemize}
 *   \item Point one
 * \end{itemize}
 * SECTION END
 *
 * More Markdown text.
 * }</pre>
 *
 * <h3>Global headers</h3>
 * Global headers must appear before the first body line and start with a
 * keyword:
 * <ul>
 *   <li>{@code TYPE <type>} — publication type; one of the
 *       {@link PublicationContent.Type} enum names (e.g. {@code PAPER},
 *       {@code BOOK})</li>
 *   <li>{@code OUTPUT <file>} — output file name</li>
 *   <li>{@code TITLE [<lang>] <text>} — publication title; the optional
 *       {@code <lang>} is a two-letter uppercase language code (e.g.
 *       {@code EN}, {@code RU}), accepted for compatibility with the
 *       presentation format and currently ignored</li>
 *   <li>{@code SUBTITLE <text>} — publication subtitle</li>
 *   <li>{@code AUTHORS <text>} — authors string</li>
 *   <li>{@code DATE <text>} — publication date</li>
 *   <li>{@code LOCATION <text>} — publication location</li>
 *   <li>{@code PUBLISHED <text>} — where or how the work was published</li>
 *   <li>{@code INSTITUTE <text>} — organization associated with the publication</li>
 *   <li>{@code KEYWORDS <text>} — indexing keywords</li>
 *   <li>{@code ISBN <text>}, {@code COPYRIGHT <text>}, {@code UDK <text>},
 *       {@code BBK <text>} — publication metadata</li>
 *   <li>{@code BOOK-TYPE <text>} — book binding or format</li>
 *   <li>{@code TITLE-PAGE-TOP-NOTE <text>} and
 *       {@code TITLE-PAGE-BOTTOM-NOTE <text>} — title page notes</li>
 * </ul>
 * All global headers are optional. Empty lines between headers are ignored.
 *
 * <h3>Disabling headers</h3>
 * When headers are disabled (via {@link #PublicationParser(boolean)} with
 * {@code false}), the parser skips the headers phase entirely. Every line
 * of the input is treated as body content and processed through the states
 * phase. This is useful when the input is known to contain only sections
 * without any global metadata.
 *
 * <h3>Implicit Markdown sections</h3>
 * After the global headers, the parser automatically starts an implicit
 * Markdown section. All ordinary text lines are accumulated into the
 * current implicit Markdown section. Implicit Markdown sections have no
 * metadata section: the keywords {@code ID}, {@code LABEL},
 * {@code LISTING_LANG}, and {@code CAPTION} are ordinary text inside them.
 *
 * <h3>Explicit non-Markdown sections</h3>
 * A non-Markdown section starts with {@code SECTION BEGIN [type]} and ends
 * with {@code SECTION END}. The optional {@code type} is a case-insensitive
 * name matching one of the {@link SectionType} enum constants except
 * {@link SectionType#MARKDOWN MARKDOWN} (e.g. {@code LATEX},
 * {@code EQUATION}, {@code TABLE}, {@code LISTING}, {@code METAPOST},
 * {@code GNUPLOT}, {@code PLANTUML}, {@code GRAPHVIZ_DOT}, etc.).
 * <p>
 * {@code SECTION BEGIN} with an omitted or unrecognised type, and
 * {@code SECTION BEGIN MARKDOWN}, are not section boundaries. Such lines
 * are appended to the current implicit Markdown section as ordinary text.
 * <p>
 * Before a non-Markdown section is opened, the current implicit Markdown
 * section is committed if it contains any source lines. After the explicit
 * section's {@code SECTION END}, the parser starts a new implicit Markdown
 * section. Empty implicit Markdown sections are never emitted.
 * <p>
 * Within a non-Markdown section, optional metadata lines may appear before
 * source content:
 * <ul>
 *   <li>{@code ID <text>} — section identifier used for cross-referencing</li>
 *   <li>{@code LABEL <text>} — LaTeX label for the section</li>
 *   <li>{@code LISTING_LANG <text>} — programming language for listing sections</li>
 *   <li>{@code CAPTION <text>} — caption text for the section</li>
 * </ul>
 * The first line inside an explicit section that does not match any metadata
 * keyword ends the metadata section. That line and all subsequent lines until
 * {@code SECTION END} form the section source content. Empty lines before
 * the first metadata or source line are skipped.
 * <p>
 * A {@code SECTION END} line that is not currently closing an explicit
 * non-Markdown section is appended to the current implicit Markdown section
 * as ordinary text and has no special effect.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * var content = PublicationParser.parsePublication(lines);
 * }</pre>
 *
 * @see PublicationContent
 * @see PublicationContent.Section
 * @see SectionType
 */
public final class PublicationParser extends TextStateParser<PublicationContent>
{
    // ---- Regex patterns ----

    /** Matches a global TYPE header. */
    static final Pattern PAT_HEADER_TYPE = Pattern.compile(
	"^\\s*TYPE\\s+(.*)\\s*$");

    /** Matches a global OUTPUT header. */
    static final Pattern PAT_HEADER_OUTPUT = Pattern.compile(
	"^\\s*OUTPUT\\s+(.*)\\s*$");

    /**
     * Matches a global TITLE header with an optional language code.
     * Group 1 captures the optional two-letter language code (e.g. {@code EN}),
     * group 2 captures the title text. The language code is accepted for
     * compatibility with the presentation format and is currently ignored.
     */
    static final Pattern PAT_HEADER_TITLE = Pattern.compile(
	"^\\s*TITLE\\s+(?:([A-Z]{2})\\s+)?(.*)\\s*$");

    /** Matches a global SUBTITLE header. */
    static final Pattern PAT_HEADER_SUBTITLE = Pattern.compile(
	"^\\s*SUBTITLE\\s+(.*)\\s*$");

    /** Matches a global AUTHORS header. */
    static final Pattern PAT_HEADER_AUTHORS = Pattern.compile(
	"^\\s*AUTHORS\\s+(.*)\\s*$");

    /** Matches a global DATE header. */
    static final Pattern PAT_HEADER_DATE = Pattern.compile(
	"^\\s*DATE\\s+(.*)\\s*$");

    /** Matches a global LOCATION header. */
    static final Pattern PAT_HEADER_LOCATION = Pattern.compile(
	"^\\s*LOCATION\\s+(.*)\\s*$");

    /** Matches a global PUBLISHED header. */
    static final Pattern PAT_HEADER_PUBLISHED = Pattern.compile(
	"^\\s*PUBLISHED\\s+(.*)\\s*$");

    /** Matches a global INSTITUTE header. */
    static final Pattern PAT_HEADER_INSTITUTE = Pattern.compile(
	"^\\s*INSTITUTE\\s+(.*)\\s*$");

    /** Matches a global KEYWORDS header. */
    static final Pattern PAT_HEADER_KEYWORDS = Pattern.compile(
	"^\\s*KEYWORDS\\s+(.*)\\s*$");

    /** Matches a global ISBN header. */
    static final Pattern PAT_HEADER_ISBN = Pattern.compile(
	"^\\s*ISBN\\s+(.*)\\s*$");

    /** Matches a global COPYRIGHT header. */
    static final Pattern PAT_HEADER_COPYRIGHT = Pattern.compile(
	"^\\s*COPYRIGHT\\s+(.*)\\s*$");

    /** Matches a global UDK header. */
    static final Pattern PAT_HEADER_UDK = Pattern.compile(
	"^\\s*UDK\\s+(.*)\\s*$");

    /** Matches a global BBK header. */
    static final Pattern PAT_HEADER_BBK = Pattern.compile(
	"^\\s*BBK\\s+(.*)\\s*$");

    /** Matches a global BOOK-TYPE header. */
    static final Pattern PAT_HEADER_BOOK_TYPE = Pattern.compile(
	"^\\s*BOOK-TYPE\\s+(.*)\\s*$");

    /** Matches a global TITLE-PAGE-TOP-NOTE header. */
    static final Pattern PAT_HEADER_TITLE_PAGE_TOP_NOTE = Pattern.compile(
	"^\\s*TITLE-PAGE-TOP-NOTE\\s+(.*)\\s*$");

    /** Matches a global TITLE-PAGE-BOTTOM-NOTE header. */
    static final Pattern PAT_HEADER_TITLE_PAGE_BOTTOM_NOTE = Pattern.compile(
	"^\\s*TITLE-PAGE-BOTTOM-NOTE\\s+(.*)\\s*$");

    /** Matches {@code SECTION BEGIN [type]}. Group 2 captures the optional section type. */
    static final Pattern PAT_SECTION_BEGIN = Pattern.compile(
	"^\\s*SECTION\\s+BEGIN(\\s+([A-Za-z_][A-Za-z0-9_]*))?\\s*$");

    /** Matches {@code SECTION END}. */
    static final Pattern PAT_SECTION_END = Pattern.compile(
	"^\\s*SECTION\\s+END\\s*$");

    /** Matches a section-level ID metadata line. */
    static final Pattern PAT_META_ID = Pattern.compile(
	"^\\s*ID\\s+(.*)\\s*$");

    /** Matches a section-level LABEL metadata line. */
    static final Pattern PAT_META_LABEL = Pattern.compile(
	"^\\s*LABEL\\s+(.*)\\s*$");

    /** Matches a LISTING_LANG metadata line. */
    static final Pattern PAT_META_LISTING_LANG = Pattern.compile(
	"^\\s*LISTING_LANG\\s+(.*)\\s*$");

    /** Matches a CAPTION metadata line. */
    static final Pattern PAT_META_CAPTION = Pattern.compile(
	"^\\s*CAPTION\\s+(.*)\\s*$");

    /**
     * Immutable list of all header matchers. Used when headers are enabled.
     */
    static final List<HeaderLine<PublicationContent>> ALL_HEADER_LINES = List.of(
	new TypeHeader(),
	new OutputHeader(),
	new TitleHeader(),
	new SubtitleHeader(),
	new AuthorsHeader(),
	new DateHeader(),
	new LocationHeader(),
	new PublishedHeader(),
	new InstituteHeader(),
	new KeywordsHeader(),
	new IsbnHeader(),
	new CopyrightHeader(),
	new UdkHeader(),
	new BbkHeader(),
	new BookTypeHeader(),
	new TitlePageTopNoteHeader(),
	new TitlePageBottomNoteHeader());

    // ---- Header matchers ----

    /**
     * Matches a line as a global header entry during the headers phase.
     * <p>
     * Each implementation checks whether the given trimmed line starts with
     * a specific keyword and, if so, updates the corresponding field in
     * {@link PublicationContent}.
     */
    static abstract class AbstractHeaderLine implements HeaderLine<PublicationContent>
    {
	final Pattern pattern;

	AbstractHeaderLine(Pattern pattern)
	{
	    this.pattern = pattern;
	}

	@Override public final boolean parse(String line, PublicationContent publ)
	{
	    final var m = pattern.matcher(line);
	    if (m.matches())
	    {
		apply(m, publ);
		return true;
	    }
	    return false;
	}

	abstract void apply(Matcher m, PublicationContent publ);
    }

    static final class TypeHeader extends AbstractHeaderLine
    {
	TypeHeader() { super(PAT_HEADER_TYPE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setType(resolveType(m.group(1)));
	}
    }

    static final class OutputHeader extends AbstractHeaderLine
    {
	OutputHeader() { super(PAT_HEADER_OUTPUT); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setOutFile(m.group(1));
	}
    }

    static final class TitleHeader extends AbstractHeaderLine
    {
	TitleHeader() { super(PAT_HEADER_TITLE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    // Group 1 is the optional language code (currently ignored),
	    // group 2 is the title text.
	    publ.setTitle(m.group(2));
	}
    }

    static final class SubtitleHeader extends AbstractHeaderLine
    {
	SubtitleHeader() { super(PAT_HEADER_SUBTITLE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setSubtitle(m.group(1));
	}
    }

    static final class AuthorsHeader extends AbstractHeaderLine
    {
	AuthorsHeader() { super(PAT_HEADER_AUTHORS); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setAuthors(m.group(1));
	}
    }

    static final class DateHeader extends AbstractHeaderLine
    {
	DateHeader() { super(PAT_HEADER_DATE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setDate(m.group(1));
	}
    }

    static final class LocationHeader extends AbstractHeaderLine
    {
	LocationHeader() { super(PAT_HEADER_LOCATION); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setLocation(m.group(1));
	}
    }

    static final class PublishedHeader extends AbstractHeaderLine
    {
	PublishedHeader() { super(PAT_HEADER_PUBLISHED); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setPublished(m.group(1));
	}
    }

    static final class InstituteHeader extends AbstractHeaderLine
    {
	InstituteHeader() { super(PAT_HEADER_INSTITUTE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setOrg(m.group(1));
	}
    }

    static final class KeywordsHeader extends AbstractHeaderLine
    {
	KeywordsHeader() { super(PAT_HEADER_KEYWORDS); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setKeywords(m.group(1));
	}
    }

    static final class IsbnHeader extends AbstractHeaderLine
    {
	IsbnHeader() { super(PAT_HEADER_ISBN); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setIsbn(m.group(1));
	}
    }

    static final class CopyrightHeader extends AbstractHeaderLine
    {
	CopyrightHeader() { super(PAT_HEADER_COPYRIGHT); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setCopyright(m.group(1));
	}
    }

    static final class UdkHeader extends AbstractHeaderLine
    {
	UdkHeader() { super(PAT_HEADER_UDK); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setUdk(m.group(1));
	}
    }

    static final class BbkHeader extends AbstractHeaderLine
    {
	BbkHeader() { super(PAT_HEADER_BBK); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setBbk(m.group(1));
	}
    }

    static final class BookTypeHeader extends AbstractHeaderLine
    {
	BookTypeHeader() { super(PAT_HEADER_BOOK_TYPE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setBookType(m.group(1));
	}
    }

    static final class TitlePageTopNoteHeader extends AbstractHeaderLine
    {
	TitlePageTopNoteHeader() { super(PAT_HEADER_TITLE_PAGE_TOP_NOTE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setTitlePageTopNote(m.group(1));
	}
    }

    static final class TitlePageBottomNoteHeader extends AbstractHeaderLine
    {
	TitlePageBottomNoteHeader() { super(PAT_HEADER_TITLE_PAGE_BOTTOM_NOTE); }
	@Override void apply(Matcher m, PublicationContent publ)
	{
	    publ.setTitlePageBottomNote(m.group(1));
	}
    }

    // ---- States ----

    /**
     * The state that accumulates an implicit Markdown section.
     * <p>
     * This is the parser's initial state and is also recreated after every
     * explicit non-Markdown section. It has no metadata phase: every line
     * passed to it is source content. When committed, it is added to the
     * publication only if it collected at least one source line.
     */
    static final class ImplicitMarkdownState implements State<PublicationContent>
    {
	final List<String> sourceLines = new ArrayList<>();

	@Override public void onLine(String line, PublicationContent publ)
	{
	    sourceLines.add(line);
	}

	@Override public void commit(PublicationContent publ)
	{
	    if (sourceLines.isEmpty())
		return;
	    addSection(publ, new Section(SectionType.MARKDOWN, null, null, null,
		List.copyOf(sourceLines), null, null));
	}
    }

    /**
     * The state that accumulates a single explicit non-Markdown section.
     * <p>
     * A section begins when {@code SECTION BEGIN} is encountered and ends at
     * {@code SECTION END}. Within the section, optional metadata lines
     * ({@code ID}, {@code LABEL}, {@code LISTING_LANG}, {@code CAPTION})
     * are parsed first. The first line that does not match any metadata
     * keyword starts the source section. All subsequent lines (including
     * that first non-metadata line) are collected as source content.
     * <p>
     * When {@link #commit} is called, the accumulated data is wrapped into
     * a {@link Section} and appended to the publication's section list.
     */
    static final class SectionState implements State<PublicationContent>
    {
	final SectionType sectionType;
	String sectionId;
	String sectionLabel;
	String sectionListingLang;
	String sectionCaption;
	final List<String> sourceLines = new ArrayList<>();
	boolean inMetadata = true;
	boolean seenAnyNonEmpty = false;

	SectionState(SectionType sectionType)
	{
	    this.sectionType = sectionType;
	}

	@Override public void onLine(String line, PublicationContent publ)
	{
	    if (!inMetadata)
	    {
		sourceLines.add(line);
		return;
	    }
	    final var trimmed = line.trim();
	    if (trimmed.isEmpty())
	    {
		// In metadata phase, skip empty lines before any content
		if (!seenAnyNonEmpty)
		    return;
		// After we've seen metadata, an empty line starts source
		inMetadata = false;
		sourceLines.add(line);
		return;
	    }

	    seenAnyNonEmpty = true;

	    var m = PAT_META_ID.matcher(trimmed);
	    if (m.matches())
	    {
		sectionId = m.group(1);
		return;
	    }

	    m = PAT_META_LABEL.matcher(trimmed);
	    if (m.matches())
	    {
		sectionLabel = m.group(1);
		return;
	    }

	    m = PAT_META_LISTING_LANG.matcher(trimmed);
	    if (m.matches())
	    {
		sectionListingLang = m.group(1);
		return;
	    }

	    m = PAT_META_CAPTION.matcher(trimmed);
	    if (m.matches())
	    {
		sectionCaption = m.group(1);
		return;
	    }

	    // First non-metadata, non-empty line: switch to source mode
	    inMetadata = false;
	    sourceLines.add(line);
	}

	@Override public void commit(PublicationContent publ)
	{
	    final var section = new Section(sectionType, sectionId, sectionLabel,
		sectionListingLang, List.copyOf(sourceLines), null,
		sectionCaption == null?null:List.of(sectionCaption));
	    addSection(publ, section);
	}
    }

    // ---- State-boundary matchers ----

    /**
     * Detects {@code SECTION BEGIN [type]} and creates a new
     * {@link SectionState} for explicit non-Markdown types.
     * <p>
     * {@code SECTION BEGIN} with an omitted or unrecognised type, and
     * {@code SECTION BEGIN MARKDOWN}, are not boundaries. In those cases
     * this matcher returns {@code null}, so the line is dispatched to the
     * current state as ordinary text.
     */
    static final class SectionBeginMatcher implements NewStateLine<PublicationContent>
    {
	@Override public State<PublicationContent> parse(String line,
		State<PublicationContent> currentState, PublicationContent publ)
	{
	    final var m = PAT_SECTION_BEGIN.matcher(line);
	    if (!m.matches())
		return null;

	    final var typeStr = m.group(2);
	    final var sectionType = resolveExplicitSectionType(typeStr);
	    return sectionType == null?null:new SectionState(sectionType);
	}
    }

    /**
     * Detects {@code SECTION END} and returns a new implicit Markdown state,
     * effectively closing the current explicit section.
     * <p>
     * The parser will call {@link State#commit} on the current
     * {@link SectionState} before switching, which adds the completed
     * section to the model. If the current state is not an explicit
     * section, {@code SECTION END} is not a boundary and this matcher
     * returns {@code null}.
     */
    static final class SectionEndMatcher implements NewStateLine<PublicationContent>
    {
	@Override public State<PublicationContent> parse(String line,
		State<PublicationContent> currentState, PublicationContent publ)
	{
	    if (!PAT_SECTION_END.matcher(line).matches())
		return null;
	    if (currentState instanceof SectionState)
		return new ImplicitMarkdownState();
	    return null;
	}
    }

    // ---- Constructors ----

    /**
     * Creates a new publication parser with header processing enabled.
     * <p>
     * This is equivalent to {@code new PublicationParser(true)}.
     */
    public PublicationParser()
    {
	this(true);
    }

    /**
     * Creates a new publication parser with optional header processing.
     * <p>
     * When {@code enableHeaders} is {@code true}, the parser recognises
     * global header lines (such as {@code TITLE}, {@code AUTHORS},
     * {@code INSTITUTE}, etc.) before the first body line. When
     * {@code false}, the headers phase is skipped entirely and every line
     * is treated as body content, producing only sections.
     *
     * @param enableHeaders {@code true} to enable global header processing,
     *                      {@code false} to skip the headers phase
     */
    public PublicationParser(boolean enableHeaders)
    {
	super(new PublicationContent(),
	      new ImplicitMarkdownState(),
	      enableHeaders?ALL_HEADER_LINES:List.of(),
	      List.of(new SectionBeginMatcher(),
		      new SectionEndMatcher()), !enableHeaders);
    }

    // ---- Public API ----

    /**
     * Returns the parsed {@link PublicationContent} model.
     * <p>
     * This method should be called after {@link #parse} to retrieve the
     * result. The returned model is the same instance that was passed to
     * the constructor and mutated during parsing.
     *
     * @return the populated publication content, never {@code null}
     */
    public PublicationContent getResult()
    {
	return model;
    }

    /**
     * Convenience method that parses a list of lines with headers enabled
     * and returns the populated {@link PublicationContent}.
     *
     * @param lines the lines of a publication file to parse,
     *              must not be {@code null}
     * @return the parsed publication content, never {@code null}
     * @throws NullPointerException if {@code lines} is {@code null}
     */
    static public PublicationContent parsePublication(List<String> lines)
    {
	return parsePublication(lines, true);
    }

    /**
     * Convenience method that parses a list of lines and returns the
     * populated {@link PublicationContent}.
     *
     * @param lines the lines of a publication file to parse,
     *              must not be {@code null}
     * @param enableHeaders {@code true} to enable global header processing,
     *                      {@code false} to skip the headers phase
     * @return the parsed publication content, never {@code null}
     * @throws NullPointerException if {@code lines} is {@code null}
     */
    static public PublicationContent parsePublication(List<String> lines, boolean enableHeaders)
    {
	final var parser = new PublicationParser(enableHeaders);
	parser.parse(lines);
	return parser.getResult();
    }

    /**
     * Adds a section to the publication's section list, creating the list
     * lazily if necessary.
     *
     * @param publ the publication content to update, must not be {@code null}
     * @param section the section to add, must not be {@code null}
     */
    static private void addSection(PublicationContent publ, Section section)
    {
	requireNonNull(publ, "publ can't be null");
	requireNonNull(section, "section can't be null");
	var sections = publ.getSections();
	if (sections == null)
	{
	    sections = new ArrayList<>();
	    publ.setSections(sections);
	}
	sections.add(section);
    }

    /**
     * Resolves a case-insensitive publication type string.
     *
     * @param typeStr the type string, may be {@code null} or empty
     * @return the resolved {@link PublicationContent.Type}, or {@code null}
     *         if the string is empty or unrecognised
     */
    static PublicationContent.Type resolveType(String typeStr)
    {
	if (typeStr == null || typeStr.isEmpty())
	    return null;
	try
	{
	    return PublicationContent.Type.valueOf(typeStr.toUpperCase());
	}
	catch (IllegalArgumentException e)
	{
	    return null;
	}
    }

    /**
     * Resolves a case-insensitive explicit section type string.
     * <p>
     * Only non-Markdown section types are valid for explicit
     * {@code SECTION BEGIN} boundaries. A {@code null} or empty type, an
     * unrecognised type, and {@link SectionType#MARKDOWN} all resolve to
     * {@code null}.
     *
     * @param typeStr the type string, may be {@code null} or empty
     * @return the resolved non-Markdown {@link SectionType}, or {@code null}
     */
    static SectionType resolveExplicitSectionType(String typeStr)
    {
	if (typeStr == null || typeStr.isEmpty())
	    return null;
	final SectionType type;
	try
	{
	    type = SectionType.valueOf(typeStr.toUpperCase());
	}
	catch (IllegalArgumentException e)
	{
	    return null;
	}
	return type == SectionType.MARKDOWN?null:type;
    }
}

