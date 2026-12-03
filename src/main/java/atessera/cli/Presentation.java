// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.cli;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.regex.*;
import java.io.*;
import java.nio.file.*;
import org.apache.logging.log4j.*;
import org.apache.commons.io.*;

import atessera.json.*;
import atessera.markup.*;
import atessera.comp.*;
import atessera.pres.*;
import atessera.templ.*;

import static java.util.Objects.*;
import static java.nio.file.Files.*;
import static java.util.concurrent.Executors.*;
import static java.util.stream.Collectors.*;
import static atessera.util.TextUtils.*;
import static atessera.util.IdStr.*;

/**
 * Compiles presentations from {@code .pres} source files.
 * <p>
 * This class backs the {@code pres} command-line subcommand. It loads
 * presentation sources, applies optional final frames and default metadata,
 * precompiles embedded MetaPost, GNUPlot and PlantUML sources into PDF
 * images, translates each presentation to Beamer LaTeX and finally runs
 * {@link PdfLatex} to produce the resulting PDF.
 * </p>
 */
final class Presentation
{
    private static final Logger log = LogManager.getLogger();

    /** Parsed {@code pres} subcommand arguments. */
    final Args.Presentation args;

    /** Velocity template repository used to render support sources. */
    final EngineFactory engineFactory;

    /** The global final frame source lines, or {@code null} if not configured. */
    final List<String> finalFrame;

    /** Precompiled images shared by all processed presentations. */
    final Map<String, byte[]> imagesToInclude = new HashMap<>();

    /**
     * Creates a presentation compiler for the given command-line arguments.
     *
     * @param args the parsed {@code pres} subcommand arguments
     */
    Presentation(Args.Presentation args)
    {
        this.args = args;
        final var templ = new HashMap<String, List<String>>();
        templ.put("presentation.vm", readJavaResource(getClass(), requireNonNullElse(args.templ, "dark-neon") + "-presentation.vm"));
        templ.put("metapost.vm", readJavaResource(getClass(), requireNonNullElse(args.templ, "dark-neon") + "-metapost.vm"));
        templ.put("gnuplot.vm", readJavaResource(getClass(), requireNonNullElse(args.templ, "dark-neon") + "-gnuplot.vm"));
        templ.put("plantuml.vm", readJavaResource(getClass(), requireNonNullElse(args.templ, "dark-neon") + "-plantuml.vm"));
        this.engineFactory = new EngineFactory(templ);
        // Preparing the final frame if needed.
        if (args.finalFrame != null)
        {
            finalFrame = readTextFile(Paths.get(args.finalFrame));
        } else
        {
            finalFrame = null;
        }
        // Inserting mandatory images.
        if (args.includeImages != null)
        {
            imagesToInclude.putAll(args.includeImages.stream()
                .map(s -> Paths.get(s))
                .filter(s -> (
                    s.getFileName().toString().toLowerCase().endsWith(".jpg") ||
                    s.getFileName().toString().toLowerCase().endsWith(".png") ||
                    s.getFileName().toString().toLowerCase().endsWith(".svg")))
                .collect(toMap(s -> s.getFileName().toString().substring(0, s.getFileName().toString().length() - 4) + ".pdf",
                    s -> {
                        log.trace("Including {}", s.toString());
                        try
                        {
                            final var data = new ByteArrayOutputStream();
                            try (final var is = newInputStream(s))
                            {
                                IOUtils.copy(is, data);
                            }
                            final var bmpComp = new Bitmap(new LocalCompiler(), data.toByteArray(), s.getFileName().toString().toLowerCase().substring(s.getFileName().toString().length() - 3));
                            if (!bmpComp.compile())
                            {
                                log.error("Unable to convert to PDF {}: {}", s.toString(), bmpComp.getLog());
                                throw new IllegalStateException("Unable to convert to PDF " + s.toString());
                            }
                            return bmpComp.getOutput();
                        }
                        catch(IOException ex)
                        {
                            log.error("Unable to process {} to PDF", s.toString(), ex);
                            throw new IllegalArgumentException(ex);
                        }
                    })));
        }
    }

    /**
     * Processes all requested presentation files.
     *
     * @return the process exit code: {@code 0} on success, {@code 1} if at
     *         least one presentation failed
     * @throws IOException if an I/O error occurs while walking input files
     */
    int run() throws IOException
    {
        final Path outDir;
        if (args.outDir != null && !args.outDir.isEmpty())
        {
            outDir = Paths.get(args.outDir);
        } else
        {
            outDir = Paths.get(".");
        }
        final List<Path> files;
        if (args.scan != null)
        {
            final var pat = Pattern.compile(args.scan);
            files = new ArrayList<>();
            for(var f: args.files)
            {
                try (final var s = walk(Paths.get(f)))
                {
                    files.addAll(s.filter(e -> {
                        final var n = e.getFileName().toString();
                        return (n.endsWith(".pres") || n.endsWith(".PRES")) && isMatchingFile(e, pat);
                    }).toList());
                }
            }
        } else
        {
            files = args.files.stream().map(e -> Paths.get(e)).toList();
        }

        final var success = new AtomicBoolean(true);
        final var exec = newFixedThreadPool(8);
        for(var f: files)
        {
            exec.submit(() -> {
                try
                {
                    if (success.get())
                    {
                        processFile(f, outDir);
                    }
                }
                catch(Exception ex)
                {
                    log.error("Compilation of {} failed", f.toString(), ex);
                    success.set(false);
                }
            });
        }
        exec.shutdown();
        try
        {
            if (!exec.awaitTermination(30, TimeUnit.MINUTES))
            {
                log.warn("Awaiting termination timeout expired (30 min), cancelling tasks");
                exec.shutdownNow();
            }
        }
        catch(InterruptedException ex)
        {
            log.info("Strong tasks cancelling", ex);
            exec.shutdownNow();
        }
        if (!success.get())
        {
            log.error("Compilation of presentations failed");
            return 1;
        }
        log.info("All presentations compiled successfully");
        return 0;
    }

    /**
     * Compiles a single presentation file and writes its PDF to the output
     * directory.
     *
     * @param f the presentation source file
     * @param outDir the directory to which the generated PDF is written
     * @throws IOException if an I/O error occurs while reading or writing files
     */
    void processFile(Path f, Path outDir) throws IOException
    {
        log.trace("Processing {}", f.toString());
        final var text = readTextFile(f);
        // Processing the final frame.
        final List<String> finalFrame;
        if (args.localFinalFrame != null && exists(f.resolveSibling(args.localFinalFrame)))
        {
            log.trace("Reading local final frame {}", args.localFinalFrame);
            finalFrame = readTextFile(f.resolveSibling(args.localFinalFrame));
        } else
        {
            finalFrame = this.finalFrame;
        }
        // Loading the presentation.
        final var c = PresentationParser.parsePresentation(text);
        c.setAuthors(requireNonNullElse(c.getAuthors(), requireNonNullElse(args.defaultAuthors, "")));
        c.setInstitute(requireNonNullElse(c.getInstitute(), requireNonNullElse(args.defaultInstitute, "")));
        c.setFrames(requireNonNullElse(c.getFrames(), Collections.emptyList()));
        if (finalFrame != null)
        {
            final var fr = new PresentationContent.Frame();
            c.getFrames().add(fr);
            fr.setType(PresentationContent.FrameType.LATEX);
            fr.setSource(finalFrame);
        }
        // Assigning arbitrary IDs to frames.
        for(var fr: c.getFrames())
        {
            fr.setId(getRandomId(8));
        }
        // Preparing images.
        final var images = new HashMap<String, byte[]>(imagesToInclude);

        images.putAll(c.getFrames().stream()
            .filter(s -> s.getType() == PresentationContent.FrameType.METAPOST ||
                s.getType() == PresentationContent.FrameType.GNUPLOT ||
                s.getType() == PresentationContent.FrameType.PLANTUML)
            .collect(toMap(s -> s.getId() + ".pdf",
                s -> {
                    final byte[] res;
                    switch(s.getType())
                    {
                    case PLANTUML:
                        {
                            final var comp = new PlantUml(new LocalCompiler(), new PlantUmlTemplate(engineFactory).setText(s.getSource()).renderToStringList());
                            if (!comp.compile())
                            {
                                log.error("PlantUML compilation failed:\n{}", comp.getLog().stream().collect(joining("\n")));
                                throw new IllegalStateException("PlantUML compilation failed:\n" + comp.getLog().stream().collect(joining("\n")));
                            }
                            res = comp.getOutput();
                        }
                        break;
                    case METAPOST:
                        {
                            final var comp = new Metapost(new LocalCompiler(), new MetapostTemplate(engineFactory).setText(s.getSource()).renderToStringList());
                            if (!comp.compile())
                            {
                                log.error("Metapost compilation failed:\n{}", comp.getLog().stream().collect(joining("\n")));
                                throw new IllegalStateException("Metapost compilation failed:\n" + comp.getLog().stream().collect(joining("\n")));
                            }
                            res = comp.getOutput();
                        }
                        break;
                    case GNUPLOT:
                        {
                            final var comp = new GNUPlot(new LocalCompiler(), new GNUPlotTemplate(engineFactory).setText(s.getSource()).renderToStringList());
                            if (!comp.compile())
                            {
                                log.error("GNU Plot compilation failed:\n{}", comp.getLog().stream().collect(joining("\n")));
                                throw new IllegalStateException("GNU Plot compilation failed:\n" + comp.getLog().stream().collect(joining("\n")));
                            }
                            res = comp.getOutput();
                        }
                        break;
                    default:
                        throw new IllegalArgumentException("Illegal section type");
                    }
                    return res;
                })));

        // Generating latex.
        final var tr = new TexTranslator(engineFactory, c, requireNonNullElse(args.footline, c.getInstitute()));
        final var mainSource = tr.translate();
        for(var i: mainSource)
        {
            System.out.println(i);
        }

        // Collecting external images with references from the generated latex document.
        images.putAll(tr.getReferencedImages().stream()
            .collect(toMap(e -> e.substring(0, e.length() - 4) + ".pdf",
                e -> {
                    log.trace("Including the referenced image {}", e);
                    final Path path;
                    if (args.imagesDirs != null)
                    {
                        Path p = null;
                        for(var d: args.imagesDirs)
                        {
                            final var img = Paths.get(d).resolve(e);
                            if (exists(img) && !isDirectory(img))
                            {
                                p = img;
                                break;
                            }
                        }
                        if (p != null)
                        {
                            path = p;
                        } else
                        {
                            path = f.resolveSibling(e);
                        }
                    } else
                    {
                        path = f.resolveSibling(e);
                    }
                    try
                    {
                        final var os = new ByteArrayOutputStream();
                        try (final var is = newInputStream(path))
                        {
                            IOUtils.copy(is, os);
                        }
                        os.flush();
                        return os.toByteArray();
                    }
                    catch(IOException ex)
                    {
                        throw new RuntimeException(ex);
                    }
                })));
        // Compiling the resulting PDF.
        final var comp = new PdfLatex(new LocalCompiler(), mainSource, images, new HashMap<>());
        final var res = comp.compile();
        if (!res)
        {
            log.error("Compilation failed:\n{}", comp.getLog().stream().collect(joining("\n")));
            throw new IllegalStateException("Failed compilation of " + f.toString());
        }
        if (requireNonNullElse(c.getOutput(), "").trim().isEmpty())
        {
            throw new IllegalArgumentException("No output file name in " + f.toString());
        }
        final var outFile = outDir.resolve(c.getOutput().trim());
        log.info("Writing {}", outFile.getFileName().toString());
        try (final var is = new ByteArrayInputStream(comp.getOutput()))
        {
            try (final var os = newOutputStream(outFile))
            {
                IOUtils.copy(is, os);
                os.flush();
            }
        }
    }

    /**
     * Checks whether any line in the file matches the given regular
     * expression.
     *
     * @param p the file to scan
     * @param pat the compiled pattern
     * @return {@code true} if at least one line matches, {@code false}
     *         otherwise
     */
    private static boolean isMatchingFile(Path p, Pattern pat)
    {
        for(var s: readTextFile(p))
        {
            final var m = pat.matcher(s);
            if (m.find())
            {
                return true;
            }
        }
        return false;
    }
}

