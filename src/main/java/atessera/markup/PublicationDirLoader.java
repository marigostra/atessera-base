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
 * Loads the content of a publication from a directory.
 *
 * <p>This loader walks the supplied directory, picks supported source
 * files, sorts them by path, and assembles a
 * {@link atessera.json.PublicationContent PublicationContent} model. Each
 * matching file becomes a section; the section type is inferred from the
 * file extension. Files named {@code abstract.md} and {@code abstract.tex}
 * are treated specially as the publication abstract. Metadata from an
 * {@code INFO.txt} file, if present, is applied to the resulting content.</p>
 *
 * <p>Supported source file extensions are {@code MD}, {@code TEX},
 * {@code EQ}, {@code LST}, {@code UML}, {@code PLOT}, {@code MP},
 * {@code DOT}, {@code PY}, {@code JAVA}, and {@code PUBL}.</p>
 *
 * <p>Files with the {@code PUBL} extension are parsed as Alpha Tessera
 * publication files using {@link PublicationParser} with header processing
 * disabled. Every section produced by the parser is inserted into the
 * publication at the sorted position of the {@code .publ} file.</p>
 */
public final class PublicationDirLoader
{
    static final Pattern
	PAT_FILE_NAME = Pattern.compile("^[0-9A-Za-z_.]+(-(.+)){0,1}\\.([a-zA-Z]{2,4})$"),
	PAT_TITLE = Pattern.compile("^\\s*TITLE\\s+(.*)\\s*$"),
	PAT_AUTHORS = Pattern.compile("^\\s*AUTHORS\\s+(.*)\\s*$"),
	PAT_DATE = Pattern.compile("^\\s*DATE\\s+(.*)\\s*$"),
	PAT_LOCATION = Pattern.compile("^\\s*LOCATION\\s+(.*)\\s*$"),
			PAT_BOOK_TYPE = Pattern.compile("^\\s*BOOK-TYPE\\s+(.*)\\s*$"),
		PAT_TITLE_PAGE_TOP_NOTE = Pattern.compile("^\\s*TITLE-PAGE-TOP-NOTE\\s+(.*)\\s*$"),
			PAT_TITLE_PAGE_BOTTOM_NOTE = Pattern.compile("^\\s*TITLE-PAGE-BOTTOM-NOTE\\s+(.*)\\s*$"),
    	PAT_X_HEADER = Pattern.compile("^\\s*X:([A-Z0-9_-]+)(\\s+(.+)){0,1}\\s*$"),
		PAT_LISTING_CAPTION = Pattern.compile("^\\s*[#%]\\s*CAPTION:(.*)$");

    static final String
	ABSTRACT_MD = "abstract.md",
	ABSTRACT_TEX = "abstract.tex";

    static final Set<String> EXT = new HashSet<>(Arrays.asList("MD", "TEX", "EQ", "LST", "UML", "PLOT", "MP", "DOT", "PY", "JAVA", "PUBL"));
    final Path publDir;

    /**
     * Creates a loader for the specified publication directory.
     *
     * @param publDir the publication directory, must not be {@code null}
     */
    public PublicationDirLoader(Path publDir)
    {
	this.publDir = requireNonNull(publDir, "publDir can't be null");
    }

    /**
     * Loads the publication content from the configured directory.
     *
     * @return the loaded publication content
     * @throws IOException if an I/O error occurs while reading the directory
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
	    sect.setSource(readTextFile(latexFile));
	    return sect;
	}
	return null;
    }

    /**
     * Reads publication metadata from the specified info file and applies
     * it to the given content.
     *
     * @param path the info file path
     * @param cont the publication content to update
     */
    static void readInfo(Path path, PublicationContent cont)
    {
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
     * <p>For {@code PUBL} files the sections are obtained by parsing the
     * file with {@link PublicationParser} in headers-disabled mode. All
     * other supported files produce exactly one section.</p>
     */
    static private final class Entry
    {
	final Path path;
	final List<Section> sections;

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
	    section.setCaption(Arrays.asList(caption));
	    this.sections = List.of(section);
	}
    }
}

