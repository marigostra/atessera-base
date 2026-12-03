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
`PublicationDirLoader` loads a publication from a directory of source files.
`SmartLines` parses Dockerfile-style bracketed argument lists.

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

## 5. Workflows

### 5.1 Publication Workflow

1. The publication directory contains an optional `INFO.txt` and source files
   such as Markdown, LaTeX, equation, listing, MetaPost, GNUPlot, and PlantUML.
2. `PublicationDirLoader` assembles a `PublicationContent`.
3. `atessera.publ.TexTranslator` translates the content into LaTeX through
   `PublicationTemplate`.
4. `PdfLatex` compiles the LaTeX into PDF.
5. For web output, `HtmlTranslator` produces HTML chapter files.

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

