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

import atessera.json.*;
import atessera.markup.*;
import atessera.publ.*;
import atessera.templ.*;

import static java.util.Objects.*;
import static java.nio.file.Files.*;
import static java.util.concurrent.Executors.*;
import static atessera.util.TextUtils.*;
import static atessera.util.IdStr.*;

/**
 * Generates HTML chapter files from publication sources.
 * <p>
 * This class backs the {@code html} command-line subcommand. It loads
 * publication content from either a directory or a single publication
 * file, translates it with {@link HtmlTranslator}, and writes each
 * generated chapter file to the requested output directory.
 * </p>
 */
final class Html
{
    static private final Logger log = LogManager.getLogger();

    /** Parsed {@code html} subcommand arguments. */
    final Args.Html args;

    /** Velocity template repository used by the HTML translator. */
    final EngineFactory engineFactory;

    /**
     * Creates an HTML generator for the given command-line arguments.
     *
     * @param args the parsed {@code html} subcommand arguments
     */
    Html(Args.Html args)
    {
        if (args.dirLoader && args.scan != null)
            throw new IllegalArgumentException("Directory loader can't be used in conjunction with files scanning");
        this.args = args;
        final var templ = new HashMap<String, List<String>>();
        templ.put(EngineFactory.PUBLICATION, readJavaResource(getClass(), "publ-" + requireNonNullElse(args.templ, "article-2col-ru") + "-main.vm"));
        templ.put("plantuml.vm", readJavaResource(getClass(), "publ-plantuml.vm"));
        templ.put(EngineFactory.METAPOST, readJavaResource(getClass(), "publ-metapost.vm"));
        templ.put(EngineFactory.GNUPLOT, readJavaResource(getClass(), "publ-gnuplot.vm"));
        this.engineFactory = new EngineFactory(templ);
    }

    /**
     * Processes all requested publication files.
     *
     * @return the process exit code: {@code 0} on success, {@code 1} if at
     *         least one publication failed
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
        createDirectories(outDir);

        final List<Path> files;
        if (args.scan != null)
        {
            final var pat = Pattern.compile(args.scan);
            files = new ArrayList<>();
            for (var f: args.files)
            {
                try (final var s = walk(Paths.get(f)))
                {
                    files.addAll(s.filter(e -> {
                        final var n = e.getFileName().toString();
                        return n.endsWith(".tex") && isAutoCollected(e, pat);
                    }).toList());
                }
            }
        } else
        {
            files = args.files.stream().map(e -> Paths.get(e)).toList();
        }

        final var success = new AtomicBoolean(true);
        final var exec = newFixedThreadPool(4);
        for (var f: files)
        {
            exec.submit(() -> {
                try
                {
                    if (success.get())
                    {
                        processFile(f, outDir);
                    }
                }
                catch(Throwable ex)
                {
                    log.error("HTML generation for {} failed", f.toString(), ex);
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
            log.error("HTML generation failed");
            return 1;
        }
        log.info("All publications generated successfully");
        return 0;
    }

    /**
     * Generates HTML chapter files for a single publication and writes
     * them to the output directory.
     *
     * @param f the publication source file
     * @param outDir the directory to which the generated HTML files are written
     * @throws IOException if an I/O error occurs while reading or writing files
     */
    void processFile(Path f, Path outDir) throws IOException
    {
        log.trace("Processing {}", f.toString());
        final PublicationContent c;
        if (args.dirLoader)
        {
            c = new PublicationDirLoader(f).load();
        } else
        {
            c = PublicationParser.parsePublication(readTextFile(f));
        }
        c.setSections(requireNonNullElse(c.getSections(), Collections.emptyList()));
        log.info("{} sections", c.getSections().size());
        for (var sect: c.getSections())
        {
            sect.setId(getRandomId(8));
        }
        try (final var tr = new HtmlTranslator(engineFactory, c))
        {
            tr.translate();
            for (final var e: tr.getOutput().entrySet())
            {
                final var outFile = outDir.resolve(e.getKey());
                log.info("Writing {}", outFile.toString());
                writeTextFile(outFile, e.getValue());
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
    static private boolean isAutoCollected(Path p, Pattern pat)
    {
        for (var s: readTextFile(p))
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

