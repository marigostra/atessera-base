# Alpha Tessera Base

## Specification

## 1. Purpose

Alpha Tessera Base is a Java 17 system for implementing CI/CD mechanics that
prepare scientific publications and presentations. Authors keep sources in git
repositories, describe the document structure in a JSON model, write the
content in Markdown and other source formats, and let a continuous integration
pipeline compile the sources into PDF and HTML.

The system is intended to run headless. It invokes external tools such as
`pdflatex`, `mpost`, `gnuplot`, `plantuml`, `dvisvgm`, and `pdfcrop` in
isolated temporary directories.

## 2. Goals

- Make the JSON content model the single source of truth for a publication or
  presentation.
- Support scientific publications and Beamer presentations.
- Convert Markdown sections with mathematics into TeX and HTML.
- Compile LaTeX, MetaPost, GNUPlot, PlantUML, Graphviz, and bitmap sources to
  PDF.
- Work inside git-based CI/CD pipelines without interactive input.
- Keep external tools behind small, testable facade classes.

## 3. Non-Goals

- Alpha Tessera Base is not a graphical editor and not a web service.
- It is not a general-purpose Markdown renderer.
- It does not implement LaTeX, MetaPost, GNUPlot, or PlantUML compilers; it
  only orchestrates existing tools.
- The direct HTML output path through the CLI is not complete.

## 4. Architectural Layers

The architecture is layered. The layers are ordered by importance:

1. Data model: `atessera.json`.
2. Compilation: `atessera.comp`.
3. Markdown processing: `atessera.markdown`.
4. Utilities: `atessera.util`.

Supporting layers are: markup parsing (`atessera.markup`), templating
(`atessera.templ`), translators (`atessera.publ` and `atessera.pres`), and the
command-line interface (`atessera.cli`).

### 4.1 Data Model: atessera.json

The `atessera.json` package is the center of the system. It defines
JSON-serializable DTOs that describe the content of publications and
presentations. All translators and compilers consume these objects.

The main classes are:

- `PublicationContent`: describes a publication. It contains metadata such as
  title, subtitle, authors, date, location, publisher, organization, keywords,
  ISBN, copyright, UDK, BBK, page geometry, table-of-contents settings, and a
  list of content sections. It also has an abstract section and extension
  attributes.
- `PublicationContent.Section`: a content section with a `SectionType`, an
  identifier, a LaTeX label, a listing language, source lines, an alternative
  source, and a caption.
- `PresentationContent`: describes a presentation. It contains title,
  subtitle, authors, institute, date, theme, output name, and a list of
  frames.
- `PresentationContent.Frame`: a slide with a `FrameType`, identifier, title,
  subtitle, label, listing language, and source lines.
- `PresentationContent.Figure`: a standalone figure with a `FigureType`,
  identifier, label, and source lines.

Supported publication section types are Markdown, LaTeX, equation, table,
listing, MetaPost, GNUPlot, PlantUML, and several Graphviz layouts. Supported
presentation frame types are Markdown, LaTeX, MetaPost, GNUPlot, PlantUML,
listing, equation, and Graphviz layouts.

Both model classes provide null-safe `toJson` and `fromJson` methods. A null or
empty JSON input produces a default empty model.

### 4.2 Compilation: atessera.comp

The `atessera.comp` package provides the compilation subsystem. It follows a
three-part structure:

- Contracts:
  - `Compiler`: a strategy interface with a single `compile` method.
  - `CompilationTask`: the input DTO. It contains text sources, binary
    sources, shell commands, and file-collection rules for success and
    failure.
  - `CompilationResult`: the output DTO. It contains captured stdout and
    stderr per command, collected text and binary files, an exit code, and a
    stack trace.
- Runtime:
  - `LocalCompiler`: the default implementation. It writes the sources into a
    temporary directory, executes the commands in order, stops on the first
    non-zero exit code, and collects the requested output files.
- Facades:
  - `PdfLatex`: runs a three-pass `pdflatex` pipeline.
  - `Metapost`: runs `mpost`, `mptopdf`, and `pdfcrop`.
  - `GNUPlot`: runs `gnuplot` and `pdfcrop`.
  - `PlantUml`: runs `plantuml`, `rsvg-convert`, and copies the cropped PDF.
  - `Bitmap`: converts a bitmap to PDF and crops it.

Every facade returns success or failure, exposes the produced PDF bytes, and
provides logs or raw output for diagnostics.

### 4.3 Markdown Processing: atessera.markdown

The `atessera.markdown` package handles Markdown conversion. It is built on
commonmark-java and extends it with custom nodes, block parsers, link
processors, and renderers.

The two main renderers are:

- `LatexTarget`: converts Markdown to LaTeX.
- `HtmlTarget`: converts Markdown to HTML.

Both renderers are feature-configurable. Available features include advanced
images, citations, labels, references, extended characters, and mathematics.
The LaTeX target additionally supports silent bibliography items.

Supported syntax includes:

- Inline math: `[$ ... ]`.
- Display math: `$$ ... $$`.
- Numbered math: `$$$ ... $$$`.
- Numbered math with a label: `$$ ... $$(label)`.
- Math reference: `[@label]`.
- Citation: `[#key]`.
- Bibliography item: `*** [#key] ...`.
- Advanced image: `*** [src](alt) *** comment`.

Custom model nodes live in `atessera.markdown` and its `blocks`, `node`, and
`inline` subpackages. Parsers live in `atessera.markdown.parsers`. Link
processors live in `atessera.markdown.linkprocs`. Rendering is split between
`atessera.markdown.tex` and `atessera.markdown.renderers`.

### 4.4 Utilities: atessera.util

The `atessera.util` package contains low-level helpers:

- `ShellCmd`: runs a shell command through `/bin/bash -c` and captures stdout
  and stderr.
- `TempDir`: creates a temporary directory and recursively deletes it on
  close.
- `TextUtils`: reads and writes text files and Java resources.
- `LatexUtils`: escapes text for LaTeX with three levels of strictness.
- `IdStr`: generates random identifier strings.
- `SvgGenerator`: converts LaTeX math expressions to SVG using `latex` and
  `dvisvgm`.

### 4.5 Supporting Layers

The `atessera.markup` package provides line-oriented parsing. Its
`TextStateParser` is a reusable two-phase state machine. `PresentationParser`
parses presentation files with `FRAME BEGIN` and `FRAME END` markers.
`PublicationParser` parses publication files in which non-Markdown sections
are delimited by `SECTION BEGIN` and `SECTION END` markers and all remaining
content is implicit Markdown.
`PublicationDirLoader` loads a publication from a directory of source files.
`SmartLines` parses Dockerfile-style bracketed argument lists.

#### 4.5.1 Presentation parsing

`PresentationParser` parses a single presentation file into a
`PresentationContent` model.

A presentation file consists of optional global headers followed by a
sequence of frames. Each frame is delimited by `FRAME BEGIN` and `FRAME END`
markers.

Global headers must appear before the first `FRAME BEGIN` line and include:

- `TITLE <lang> <text>` — presentation title; `<lang>` is a two-letter
  uppercase language code such as `EN` or `RU`.
- `SUBTITLE <text>` — presentation subtitle.
- `AUTHORS <text>` — comma-separated authors.
- `INSTITUTE <text>` — institute name.
- `DATE <text>` — date string.
- `THEME <text>` — Beamer theme name.
- `OUTPUT <text>` — output file name.

Each frame starts with `FRAME BEGIN [type]` and ends with `FRAME END`. The
optional `type` is a case-insensitive `FrameType` name such as `MARKDOWN`,
`LATEX`, `METAPOST`, `GNUPLOT`, `PLANTUML`, `LISTING`, `EQUATION`, or a
Graphviz layout. If the type is omitted or unrecognised, `MARKDOWN` is used
by default.

Within a frame, optional metadata lines may appear before source content:

- `TITLE <text>` — frame title.
- `SUBTITLE <text>` — frame subtitle.
- `LABEL <text>` — cross-reference label.
- `LISTING_LANG <text>` — programming language for listing frames.

The first line inside a frame that does not match any metadata keyword ends
the metadata section. That line and all subsequent lines until `FRAME END`
form the frame source content.

#### 4.5.2 Publication parsing

`PublicationParser` is the publication counterpart of `PresentationParser`.
It uses the same line-oriented, two-phase state-machine approach from
`TextStateParser` and parses a single publication file into a
`PublicationContent` model.

A publication file consists of optional global headers followed by body
content. The body is implicitly a Markdown publication. Sections of other
types are inserted into this implicit Markdown stream as explicit delimited
blocks.

Global headers must appear before the first content line and may include:

- `TYPE <type>` — publication type; one of the `PublicationContent.Type`
  names such as `GRADUATION_WORK`, `COURSE_WORK`, `PAPER`, `THESIS`, or
  `BOOK`.
- `OUTPUT <file>` — output file name.
- `TITLE [<lang>] <text>` — publication title. The optional `<lang>` is a
  two-letter uppercase language code such as `EN` or `RU`, accepted for
  compatibility with the presentation format and currently ignored.
- `SUBTITLE <text>` — publication subtitle.
- `AUTHORS <text>` — authors string.
- `DATE <text>` — publication date.
- `LOCATION <text>` — publication location.
- `PUBLISHED <text>` — where or how the work was published.
- `INSTITUTE <text>` — organization associated with the publication.
- `KEYWORDS <text>` — indexing keywords.
- `ISBN <text>`, `COPYRIGHT <text>`, `UDK <text>`, `BBK <text>` — publication
  metadata.
- `BOOK-TYPE <text>` — book binding or format.
- `TITLE-PAGE-TOP-NOTE <text>` and `TITLE-PAGE-BOTTOM-NOTE <text>` — title
  page notes.

All global headers are optional. Empty lines between headers are ignored.

Global header processing can be disabled by constructing
`PublicationParser` with `false` or by calling
`PublicationParser.parsePublication(lines, false)`. When headers are
disabled, the parser skips the headers phase entirely and processes all
lines as body content, producing only sections.

After the global headers (or immediately, if headers are disabled), the
parser automatically starts an implicit Markdown section. All ordinary text
lines are accumulated into the current implicit Markdown section.

A non-Markdown section starts with `SECTION BEGIN [type]` and ends with
`SECTION END`. The `type` is a case-insensitive `PublicationContent.SectionType`
name such as `LATEX`, `EQUATION`, `TABLE`, `LISTING`, `METAPOST`, `GNUPLOT`,
`PLANTUML`, or a Graphviz layout. `MARKDOWN` is not a valid explicit section
type: explicit Markdown sections are not supported, because Markdown content
is implicit. `SECTION BEGIN` with an omitted or unrecognised type, and
`SECTION BEGIN MARKDOWN`, are not section boundaries; such lines are appended
to the current implicit Markdown section as ordinary text.

Before a non-Markdown section is opened, the current implicit Markdown
section is committed to the model if it contains any source lines. After the
explicit section's `SECTION END`, the parser starts a new implicit Markdown
section. Empty implicit Markdown sections are never emitted: two adjacent
non-Markdown sections produce no Markdown section between them.

Within a non-Markdown section, optional metadata lines may appear before
source content:

- `ID <text>` — section identifier used for cross-referencing.
- `LABEL <text>` — LaTeX label for the section.
- `LISTING_LANG <text>` — programming language for listing sections.
- `CAPTION <text>` — caption text for the section.

The first line inside an explicit section that does not match any metadata
keyword ends the metadata section. That line and all subsequent lines until
`SECTION END` form the section source content.

Implicit Markdown sections have no metadata section: inside them the keywords
`ID`, `LABEL`, `LISTING_LANG`, and `CAPTION` are ordinary text and do not
start metadata.

A `SECTION END` line that is not currently closing an explicit non-Markdown
section is appended to the current implicit Markdown section as ordinary text
and has no special effect.

At the end of the file, the current implicit Markdown section is committed if
it contains any source lines.

For example:

```
TITLE My Publication
AUTHORS John Doe

Introductory Markdown text.

SECTION BEGIN LATEX
LABEL sec:latex
\begin{itemize}
  \item Point one
\end{itemize}
SECTION END

More Markdown text.

SECTION BEGIN GNUPLOT
...
SECTION END
```

This input produces the sections `MARKDOWN`, `LATEX`, `MARKDOWN`, `GNUPLOT`,
and `MARKDOWN`, in that order.

#### 4.5.3 Directory publication loading

`PublicationDirLoader` loads a publication from a directory of source files
into a `PublicationContent` model.

The loader recursively walks the configured directory, selects regular files
whose names match the supported file-name pattern, reads their text, sorts
them by path, and assembles the resulting sections in sorted order.

Supported source file extensions are:

- `MD` — Markdown section.
- `TEX` — LaTeX section.
- `EQ` — equation section.
- `LST` — listing section.
- `MP` — MetaPost section.
- `UML` — PlantUML section.
- `PLOT` — GNUPlot section.
- `DOT` — Graphviz dot section.
- `PY` — listing section with `listingLang` set to `Python`.
- `JAVA` — listing section with `listingLang` set to `Java`.
- `PUBL` — Alpha Tessera publication file parsed with
  `PublicationParser` in headers-disabled mode.

Files named `abstract.md` and `abstract.tex` are not treated as regular body
sections. They are handled specially by `readAbstract()`: if `abstract.md`
exists, it becomes a Markdown abstract section; otherwise, if `abstract.tex`
exists, it becomes a LaTeX abstract section; otherwise the abstract is
`null`.

An optional `INFO.txt` file in the publication directory is processed by
`readInfo()`. Recognized metadata lines are:

- `TITLE <text>`
- `AUTHORS <text>`
- `DATE <text>`
- `LOCATION <text>`
- `BOOK-TYPE <text>`
- `TITLE-PAGE-TOP-NOTE <text>`
- `TITLE-PAGE-BOTTOM-NOTE <text>`

Each matching line updates the corresponding field on the resulting
`PublicationContent`.

Internally, every discovered file is wrapped in an `Entry`. A `PUBL` entry is
parsed with `PublicationParser.parsePublication(lines, false)`, and every
section produced by the parser becomes part of the publication at the sorted
position of the `.publ` file. Every other supported file produces exactly one
`Section`.

For a non-`PUBL` file, the file-name pattern may carry an optional label
after a hyphen, for example `intro-label.md`; that label is stored as the
section label. For section types other than `MARKDOWN` and `LATEX`, lines
matching the listing-caption pattern are removed from the section source, and
the first caption found becomes the section caption.

The main structural elements of `PublicationDirLoader` are:

- Static patterns: `PAT_FILE_NAME`, `PAT_TITLE`, `PAT_AUTHORS`, `PAT_DATE`,
  `PAT_LOCATION`, `PAT_BOOK_TYPE`, `PAT_TITLE_PAGE_TOP_NOTE`,
  `PAT_TITLE_PAGE_BOTTOM_NOTE`, `PAT_X_HEADER`, and
  `PAT_LISTING_CAPTION`.
- Static constants: `ABSTRACT_MD`, `ABSTRACT_TEX`, and the extension set
  `EXT`.
- Instance field: `publDir`.
- Constructor `PublicationDirLoader(Path publDir)`.
- Method `load()`.
- Method `readAbstract()`.
- Static method `readInfo(Path path, PublicationContent cont)`.
- Private nested class `Entry`.

The `atessera.templ` package generates source files through Apache Velocity.
`EngineFactory` configures an in-memory template repository. Template classes
include `PublicationTemplate`, `PresentationTemplate`, `MetapostTemplate`,
`GNUPlotTemplate`, and `PlantUmlTemplate`.

The `atessera.publ` package translates publications. `TexTranslator` produces
LaTeX, and `HtmlTranslator` produces HTML chapter files. `BiblioExtractor`
collects bibliography entries from Markdown sections.

The `atessera.pres` package translates presentations to Beamer LaTeX.

The `atessera.cli` package is the command-line entry point. `Main` is the
application entry point. `Args` defines the `publ` and `pres` subcommands.

### 4.6 HtmlTranslator Non-Markdown Section Rendering

`HtmlTranslator` renders PlantUML, MetaPost, and GNUPlot sections as
inline SVG images in the HTML output. Each of these section types is handled
by a dedicated method that invokes the corresponding compilation facade from
`atessera.comp`.

#### 4.6.1 Rendering rules

For each of the section types `PLANTUML`, `METAPOST`, and `GNUPLOT`:

- The source code of the section is fed to the corresponding compilation
  facade:
  - `PlantUml` for `PLANTUML` sections,
  - `Metapost` for `METAPOST` sections,
  - `GNUPlot` for `GNUPLOT` sections.
- The compiler produces an SVG representation. For `PlantUml`, SVG is
  obtained via `getSvg()`. For `Metapost` and `GNUPlot`, the PDF output is
  converted to SVG (the conversion mechanism is to be determined).
- The resulting SVG is embedded as inline SVG in the HTML page.
- If the section has a `label`, it is used as an HTML anchor `id` on the
  wrapping `<div>` so that cross-references can link to the figure.
- If the section has a `caption`, it is rendered from Markdown and placed
  below the SVG.

#### 4.6.2 HTML structure

Each figure is wrapped in a `<div>` with a CSS class identifying the section
type:

- PlantUML: `<div class="plantuml-svg">`
- GNUPlot: `<div class="gnuplot-svg">`
- MetaPost: `<div class="metapost-svg">`

The caption, when present, is wrapped in a separate `<div>` with a
corresponding class:

- PlantUML caption: `<div class="plantuml-caption">`
- GNUPlot caption: `<div class="gnuplot-caption">`
- MetaPost caption: `<div class="metapost-caption">`

These classes allow targeted CSS styling of figures and captions by type.

#### 4.6.3 Reference collection

During the first pass (`fillRefs()`), `PLANTUML` sections are treated
identically to `METAPOST` and `GNUPLOT`: their label is registered as a
figure reference using the picture counter.

#### 4.6.4 Section translation

During the second pass (`translate()`), the `switch` over section types
handles `PLANTUML`, `METAPOST`, and `GNUPLOT` in addition to `MARKDOWN`. Each
of the three types is processed by its own dedicated method:

- `renderPlantUml(Section)` — compiles via `PlantUml` facade, returns HTML
  with inline SVG.
- `renderMetapost(Section)` — compiles via `Metapost` facade, converts PDF
  to SVG, returns HTML with inline SVG.
- `renderGnuPlot(Section)` — compiles via `GNUPlot` facade, converts PDF to
  SVG, returns HTML with inline SVG.

Each method constructs the `<div>` structure described above, including the
label anchor and the rendered caption when present.

## 5. Workflows

### 5.1 Publication Workflow

1. A publication can be described either by a directory of source files
   loaded by `PublicationDirLoader`, or by a single line-oriented publication
   file parsed by `PublicationParser`.
2. The directory form contains an optional `INFO.txt` and source files such
   as Markdown, LaTeX, equation, listing, MetaPost, GNUPlot, and PlantUML.
   The single-file form contains global headers followed by implicit Markdown
   content with non-Markdown sections delimited by `SECTION BEGIN` and
   `SECTION END`.
3. The loader or parser assembles a `PublicationContent`.
4. `atessera.publ.TexTranslator` translates the content into LaTeX through
   `PublicationTemplate`.
5. `PdfLatex` compiles the LaTeX into PDF.
6. For web output, `HtmlTranslator` produces HTML chapter files. Non-Markdown
   sections (`PLANTUML`, `METAPOST`, `GNUPLOT`) are rendered as inline SVG.

### 5.2 Presentation Workflow

1. A presentation file contains global headers and frames delimited by
   `FRAME BEGIN` and `FRAME END`.
2. `PresentationParser` assembles a `PresentationContent`.
3. `atessera.pres.TexTranslator` translates the content into Beamer LaTeX
   through `PresentationTemplate`.
4. `PdfLatex` compiles the Beamer source into PDF.

### 5.3 CI/CD Usage

A CI/CD pipeline checks out the git repository, invokes the CLI with the
appropriate subcommand and output directory, and stores the generated PDF and
HTML artifacts. External tools must be installed in the CI/CD environment.

## 6. Command-Line Interface

The CLI supports two subcommands:

- `publ`: compiles a publication. Options include output directory, debug
  directory, template, directory loader, and scan regexp.
- `pres`: compiles a presentation. Options include output directory, saving
  generated LaTeX, final frame, image directories, template, footline,
  default author, default institute, and scan regexp.

A legacy simplified mode with `-i`, `-o`, and `-f` flags also exists in the
`Main` class for direct Markdown-to-TeX conversion.

## 7. Build and Dependencies

The project is built with Gradle. The Gradle plugins are `application`, `java`,
and Lombok 8.6. The source and target compatibility is Java 17.

Java dependencies include:

- commons-io
- gson
- velocity-engine-core
- commonmark 0.29.0
- log4j-core
- jcommander
- langchain4j and langchain4j-open-ai
- h2-mvstore
- jakarta.mail
- JUnit 5 for tests

External tools required at runtime include a TeX Live installation,
`dvisvgm`, `pdflatex`, `mpost`, `mptopdf`, `pdfcrop`, `gnuplot`, `plantuml`,
`rsvg-convert`, and ImageMagick `convert`.

## 8. Testing

Tests use JUnit 5. The current test suite covers `SmartLines`. Tests should be
expanded to cover the data model serialization, Markdown parsers and
renderers, and compilation task construction.

## 9. Known Gaps

- The CLI HTML path in `Main.processToHtml` returns the placeholder `FIXME`.
- There are two `SvgGenerator` classes, one in `atessera.util` and one in
  `atessera.markdown`; they should be consolidated.
- `LocalCompiler.compile` returns `null` on an internal exception even though
  the `Compiler` contract states that the result is never null.
- `TempDir` currently creates directories under `/x`, which is
  Linux-specific.
- Page references in the HTML translator produce a placeholder.
- Several classes contain `TODO` and `FIXME` comments that should be resolved.
- MetaPost and GNUPlot compilation facades currently produce only PDF output;
  inline SVG embedding in `HtmlTranslator` requires PDF-to-SVG conversion,
  either by extending the facades or by adding a conversion step in the
  HTML translation methods.

