// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markup;

import java.util.*;
import java.util.regex.*;
import java.io.*;
import java.nio.file.*;

import atessera.json.*;
import atessera.markdown.*;

import static java.util.Objects.*;
import static java.nio.file.Files.*;
import static atessera.util.TextUtils.*;
import static atessera.json.PublicationContent.*;

/**
 * Loads a {@link PublicationContent} model from a directory of source files.
 *
 * <p>This loader recursively walks the configured directory, selects regular
 * files with supported extensions, reads their text, sorts the selected files
 * by path, and converts them into a list of publication sections. Each
 * supported file normally contributes one section; a file with the
 * {@code PUBL} extension is parsed with {@link PublicationParser} and may
 * contribute several sections.</p>
 *
 * <p>Supported source file extensions and the corresponding section types
 * are:</p>
 * <ul>
 *   <li>{@code MD} &mdash; {@link SectionType#MARKDOWN MARKDOWN}</li>
 *   <li>{@code TEX} &mdash; {@link SectionType#LATEX LATEX}</li>
 *   <li>{@code EQ} &mdash; {@link SectionType#EQUATION EQUATION}</li>
 *   <li>{@code LST} &mdash; {@link SectionType#LISTING LISTING}</li>
 *   <li>{@code MP} &mdash; {@link SectionType#METAPOST METAPOST}</li>
 *   <li>{@code UML} &mdash; {@link SectionType#PLANTUML PLANTUML}</li>
 *   <li>{@code PLOT} &mdash; {@link SectionType#GNUPLOT GNUPLOT}</li>
 *   <li>{@code DOT} &mdash; {@link SectionType#GRAPHVIZ_DOT GRAPHVIZ_DOT}</li>
 *   <li>{@code PY} &mdash; {@link SectionType#LISTING LISTING} with
 *       {@code listingLang} set to {@code Python}</li>
 *   <li>{@code JAVA} &mdash; {@link SectionType#LISTING LISTING} with
 *       {@code listingLang} set to {@code Java}</li>
 *   <li>{@code PUBL} &mdash; an Alpha Tessera publication file parsed by
 *       {@link PublicationParser} with header processing disabled</li>
 * </ul>
 *
 * <p>Files named {@code abstract.md} and {@code abstract.tex} are excluded
 * from the regular section list and are handled by {@link #readAbstract()}.
 * An optional {@code INFO.txt} file is processed by
 * {@link #readInfo(Path, PublicationContent)} and its metadata is applied to
 * the resulting model.</p>
 *
 * @see PublicationParser
 * @see PublicationContent
 */
public final class PublicationDirLoader
{
    /** Matches supported file names with an optional hyphenated label. */
    static final Pattern
	PAT_FILE_NAME = Pattern.compile("^[0-9A-Za-z_.]+(-(.+)){0,1}\\.([a-zA-Z]{2,4})$");

    /** Matches the {@code TITLE} metadata line in {@code INFO.txt}. */
    static final Pattern
	PAT_TITLE = Pattern.compile("^\\s*TITLE\\s+(.*)\\s*$");

    /** Matches the {@code AUTHORS} metadata line in {@code INFO.txt}. */
    static final Pattern
	PAT_AUTHORS = Pattern.compile("^\\s*AUTHORS\\s+(.*)\\s*$");

    /** Matches the {@code DATE} metadata line in {@code INFO.txt}. */
    static final Pattern
	PAT_DATE = Pattern.compile("^\\s*DATE\\s+(.*)\\s*$");

    /** Matches the {@code LOCATION} metadata line in {@code INFO.txt}. */
    static final Pattern
	PAT_LOCATION = Pattern.compile("^\\s*LOCATION\\s+(.*)\\s*$");

    /** Matches the {@code BOOK-TYPE} metadata line in {@code INFO.txt}. */
    static final Pattern
	PAT_BOOK_TYPE = Pattern.compile("^\\s*BOOK-TYPE\\s+(.*)\\s*$");

    /** Matches the {@code TITLE-PAGE-TOP-NOTE} metadata line in {@code INFO.txt}. */
    static final Pattern
	PAT_TITLE_PAGE_TOP_NOTE = Pattern.compile("^\\s*TITLE-PAGE-TOP-NOTE\\s+(.*)\\s*$");

    /** Matches the {@code TITLE-PAGE-BOTTOM-NOTE} metadata line in {@code INFO.txt}. */
    static final Pattern
	PAT_TITLE_PAGE_BOTTOM_NOTE = Pattern.compile("^\\s*TITLE-PAGE-BOTTOM-NOTE\\s+(.*)\\s*$");

    /** Matches an extension attribute header line. */
    static final Pattern
	PAT_X_HEADER = Pattern.compile("^\\s*X:([A-Z0-9_-]+)(\\s+(.+)){0,1}\\s*$");

    /** Matches a caption line in a listing source file. */
    static final Pattern
	PAT_LISTING_CAPTION = Pattern.compile("^\\s*[#%]\\s*CAPTION:(.*)$");

    /** Name of the Markdown abstract file. */
    static final String ABSTRACT_MD = "abstract.md";

    /** Name of the LaTeX abstract file. */
    static final String ABSTRACT_TEX = "abstract.tex";

    /**
     * Set of supported source file extensions, stored in upper case.
     * Each value is matched case-insensitively against the extension part
     * of a file name.
     */
    static final Set<String> EXT = new HashSet<>(Arrays.asList(
	"MD", "TEX", "EQ", "LST", "UML", "PLOT", "MP", "DOT", "PY", "JAVA", "PUBL"));

    /** The publication directory to load. */
    final Path publDir;

    /**
     * Creates a loader for the specified publication directory.
     *
     * @param publDir the publication directory, must not be {@code null}
     * @throws NullPointerException if {@code publDir} is {@code null}
     */
    public PublicationDirLoader(Path publDir)
    {
	this.publDir = requireNonNull(publDir, "publDir can't be null");
    }

    /**
     * Loads the publication content from the configured directory.
     *
     * <p>The method walks the directory recursively, selects files that
     * match {@link #PAT_FILE_NAME} and have an extension listed in
     * {@link #EXT}, reads their text, sorts the selected files by path, and
     * assembles their sections. Files named {@link #ABSTRACT_MD} and
     * {@link #ABSTRACT_TEX} are skipped during the walk and handled
     * separately by {@link #readAbstract()}.</p>
     *
     * <p>After the sections are collected, the abstract is loaded, and an
     * optional {@code INFO.txt} file is read to fill publication
     * metadata.</p>
     *
     * @return the loaded publication content, never {@code null}
     * @throws IOException if an I/O error occurs while walking the directory
     */
    public PublicationContent load() throws IOException
    {
	final List<Entry> entries;
	try (var s = walk(publDir)){
	    entries = new ArrayList<>(s
				      .filter(p -> {
					      if (isDirectory(p))
						  return false;
					      final var fileName = p.getFileName().toString();
					      if (fileName.equals(ABSTRACT_MD) || fileName.equals(ABSTRACT_TEX))
						  return false;
					      final var m = PAT_FILE_NAME.matcher(fileName);
					      if (!m.find())
						  return false;
					      if (!EXT.contains(m.group(3).toUpperCase()))
						  return false;
					      return true;
					  })
				      .map(p -> new Entry(p, readTextFile(p)))
				      .toList());
	}
	entries.sort((e1, e2) -> {
		final Path p1 = e1.path, p2 = e2.path;
		for(int i = 0;i < Math.min(p1.getNameCount(), p2.getNameCount());i++)
		{
		    final var res = p1.toString().toUpperCase().trim().compareTo(p2.toString().toUpperCase().trim());
		    if (res != 0)
			return res;
		}
		return p1.getNameCount() < p2.getNameCount()?-1:1;
	    });
	final var c = new PublicationContent();
	c.setSections(entries.stream()
		      .flatMap(e -> e.sections.stream())
		      .toList());
	c.setAbs(readAbstract());
	readInfo(publDir.resolve("INFO.txt"), c);
	return c;
    }

    /**
     * Reads the publication abstract from {@code abstract.md} or
     * {@code abstract.tex}.
     *
     * <p>The Markdown variant takes precedence. If neither file exists, the
     * method returns {@code null}. The returned section is marked with the
     * type corresponding to the file that supplied the abstract.</p>
     *
     * @return the abstract section, or {@code null} if no abstract file exists
     */
    Section readAbstract()
    {
	final Path mdFile = publDir.resolve(ABSTRACT_MD), latexFile = publDir.resolve(ABSTRACT_TEX);
	if (exists(mdFile))
	{
	    final var sect = new Section();
	    sect.setType(SectionType.MARKDOWN);
	    sect.setSource(readTextFile(mdFile));
	    return sect;
	}
	if (exists(latexFile))
	{
	    final var sect = new Section();
	    sect.setType(SectionType.LATEX);
	    sect.setSource(readTextFile(latexFile));
	    return sect;
	}
	return null;
    }

    /**
     * Reads publication metadata from the specified info file and applies it
     * to the given content.
     *
     * <p>If the file does not exist, the method does nothing and leaves the
     * content unchanged. Each recognized non-comment line updates the
     * corresponding field on the supplied model.</p>
     *
     * @param path the info file path, must not be {@code null}
     * @param cont the publication content to update, must not be {@code null}
     */
    static void readInfo(Path path, PublicationContent cont)
    {
	requireNonNull(path, "path can't be null");
	requireNonNull(cont, "cont can't be null");
	if (!exists(path))
	    return;
	readTextFile(path).forEach(line -> {
		var m = PAT_TITLE.matcher(line);
		if (m.find())
		{
		    cont.setTitle(m.group(1).trim());
		    return;
		}
		m = PAT_AUTHORS.matcher(line);
		if (m.find())
		{
		    cont.setAuthors(m.group(1).trim());
		    return;
		}
		m = PAT_DATE.matcher(line);
		if (m.find())
		{
		    cont.setDate(m.group(1).trim());
		    return;
		}
		m = PAT_LOCATION.matcher(line);
		if (m.find())
		{
		    cont.setLocation(m.group(1).trim());
		    return;
		}
		m = PAT_BOOK_TYPE.matcher(line);
		if (m.find())
		{
		    cont.setBookType(m.group(1).trim());
		    return;
		}
		m = PAT_TITLE_PAGE_TOP_NOTE.matcher(line);
		if (m.find())
		{
		    cont.setTitlePageTopNote(m.group(1).trim());
		    return;
		}
		m = PAT_TITLE_PAGE_BOTTOM_NOTE.matcher(line);
		if (m.find())
		{
		    cont.setTitlePageBottomNote(m.group(1).trim());
		    return;
		}
	    });
    }

    /**
     * A single source file discovered while walking the publication
     * directory, along with the sections it produces.
     *
     * <p>For {@code PUBL} files, the file text is parsed by
     * {@link PublicationParser} with header processing disabled, and all
     * sections from the parsed model are retained. For every other supported
     * file, exactly one section is created from the file text.</p>
     */
    static private final class Entry
    {
	final Path path;
	final List<Section> sections;

	/**
	 * Creates an entry for the given path and text.
	 *
	 * @param path the source file path, must not be {@code null}
	 * @param text the file text, may be {@code null} to indicate no content
	 */
	Entry(Path path, List<String> text)
	{
	    this.path = requireNonNull(path, "path can't be null");
	    final var fileName = path.getFileName().toString();
	    final var m = PAT_FILE_NAME.matcher(fileName);
	    if (!m.find())
		throw new IllegalArgumentException("Illegal file name: " + fileName);
	    final var ext = m.group(3).toUpperCase();
	    if (ext.equals("PUBL"))
	    {
		final var parsed = PublicationParser.parsePublication(
		    text == null?List.<String>of():text, false);
		this.sections = parsed.getSections() == null?
		    List.of():List.copyOf(parsed.getSections());
		return;
	    }
	    final SectionType type;
	    final String listingLang;
	    switch(ext)
	    {
	    case "MD":
		type = SectionType.MARKDOWN;
		listingLang = null;
		break;
	    case "TEX":
		type = SectionType.LATEX;
		listingLang = null;
		break;
	    case "EQ":
		type = SectionType.EQUATION;
		listingLang = null;
		break;
	    case "LST":
		type = SectionType.LISTING;
		listingLang = null;
		break;
	    case "MP":
		type = SectionType.METAPOST;
		listingLang = null;
		break;
	    case "UML":
		type = SectionType.PLANTUML;
		listingLang = null;
		break;
	    case "PLOT":
		type = SectionType.GNUPLOT;
		listingLang = null;
		break;
	    case "DOT":
		type = SectionType.GRAPHVIZ_DOT;
		listingLang = null;
		break;
	    case "PY":
		type = SectionType.LISTING;
		listingLang = "Python";
		break;
	    case "JAVA":
		type = SectionType.LISTING;
		listingLang = "Java";
		break;
	    case "C":
		type = SectionType.LISTING;
		listingLang = "C";
		break;
	    case "CPP":
		type = SectionType.LISTING;
		listingLang = "C++";
		break;
	    default:
		throw new IllegalArgumentException("Unknown file extension: " + fileName);
	    }
	    final String label = m.group(2) != null?m.group(2).trim():null;
	    final List<String> sectionText;
	    final String caption;
	    if (text != null)
	    {
		if (type != SectionType.MARKDOWN && type != SectionType.LATEX)
		{
		    sectionText = text.stream()
		    .filter(s -> !PAT_LISTING_CAPTION.matcher(s).find())
		    .toList();
		    final var cap = text.stream()
		    .map(s -> {
			    final var mat = PAT_LISTING_CAPTION.matcher(s);
			    if (!mat.find())
				return "";
			    return mat.group(1).trim();
			})
		    .filter(s -> !s.isEmpty())
		    .findFirst();
		    caption = cap.isPresent()?cap.get():null;
		} else
		{
		    sectionText = text;
		    caption = null;
		}
	    } else
	    {
		sectionText = Arrays.asList();
		caption = null;
	    }
	    final var section = new Section();
	    section.setType(type);
	    section.setLabel(label);
	    section.setListingLang(listingLang);
	    section.setSource(sectionText);
	    section.setCaption(caption == null?null:List.of(caption));
	    this.sections = List.of(section);
	}
    }
}

