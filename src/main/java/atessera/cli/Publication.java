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
import atessera.publ.*;
import atessera.templ.*;

import static java.util.Objects.*;
import static java.nio.file.Files.*;
import static atessera.util.TextUtils.*;
import static java.util.stream.Collectors.*;
import static java.util.concurrent.Executors.*;
import static atessera.util.IdStr.*;

final class Publication
{
    static private final Logger log = LogManager.getLogger();

    final Args.Publication args;
    final EngineFactory engineFactory;
    
    Publication(Args.Publication args)
    {
	if (args.dirLoader && args.scan != null)
	    throw new IllegalArgumentException ("Directory loader can't be used in conjunction with files scanning");
	this.args = args;
	final var templ = new HashMap<String, List<String>>();
	templ.put(EngineFactory.PUBLICATION, readJavaResource(getClass(), "publ-" + requireNonNullElse(args.templ, "article-2col-ru") + "-main.vm"));
	templ.put("plantuml.vm", readJavaResource(getClass(), "publ-plantuml.vm"));
	templ.put(EngineFactory.METAPOST, readJavaResource(getClass(), "publ-metapost.vm"));
	templ.put(EngineFactory.GNUPLOT, readJavaResource(getClass(), "publ-gnuplot.vm"));
	this.engineFactory = new EngineFactory(templ);
    }

    int run() throws IOException
    {
	final Path outDir;
	if (args.outDir != null && !args.outDir.isEmpty())
	    outDir = Paths.get(args.outDir); else
	    outDir = Paths.get(".");
	createDirectories(outDir);
	final List<Path> files;
	if (args.scan != null)
	{
	    	    final var pat = Pattern.compile(args.scan);
	    files = new ArrayList<>();
	    for(var f: args.files)
		try (final var s = walk(Paths.get(f))) {
		    files.addAll(s.filter(e -> {
				final var n = e.getFileName().toString();
				return (n.endsWith(".tex") || n.endsWith(".tex")) && isAutoCollected(e, pat);
			    }).toList());
		}
	} else
	files = args.files.stream().map(e -> Paths.get(e)).toList();

	final var success = new AtomicBoolean(true);
	final var exec = newFixedThreadPool(4);
	for(var f: files)
	    exec.submit(() -> {
		    try {
			if (success.get())
			    processFile(f, outDir);
		    }
		    catch(Throwable ex)
		    {
			log.error("Compilation of {} failed", f.toString(), ex);
			success.set(false);
		    }
		});
	exec.shutdown();
	try {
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
	log.info("Everything compiled successfully"); 
	return 0;
    }

    void processFile(Path f, Path outDir) throws IOException
    {
    	    	    log.trace("Processing {}", f.toString());
		    final PublicationContent c;
		    if (args.dirLoader)
		    {
			final var l = new PublicationDirLoader(f);
			c = l.load();
		    } else
			c = PublicationParser.parsePublication(readTextFile(f));
	    c.setSections(requireNonNullElse(c.getSections(), Collections.emptyList()));
	    log.info("{} sections", c.getSections().size());
	    for(var sect: c.getSections())
		sect.setId(getRandomId(8));
	    final Map<String, List<String>> listings = c.getSections().stream()
	    .filter(s -> s.getType() == PublicationContent.SectionType.LISTING)
	    .collect(toMap(
			   s -> s.getId() + ".lst",
			   s -> s.getSource()
			   ));
	    final Map<String, byte[]> images = c.getSections().parallelStream()
	    .filter(s -> s.getType() == PublicationContent.SectionType.PLANTUML ||
s.getType() == PublicationContent.SectionType.METAPOST ||
		    s.getType() == PublicationContent.SectionType.GNUPLOT)
		    .collect(toMap(s -> s.getId() + ".pdf",
				   s -> {
				       final byte[] res;
		    switch(s.getType())
		    {
		    case METAPOST: {
			final var comp = new Metapost(new LocalCompiler(), new MetapostTemplate(engineFactory).setText(s.getSource()).renderToStringList());
			if (!comp.compile())
			{
			    log.error("Metapost compilation failed:\n{}", comp.getLog().stream().collect(joining("\n")));
			    throw new IllegalStateException("Metapost compilation failed:\n" + comp.getLog().stream().collect(joining("\n")));
			}
res = comp.getOutput();
		    }
			break;

					    case PLANTUML: {
						log.info("Compiling PlantUML");
			final var comp = new PlantUml(new LocalCompiler(), new PlantUmlTemplate(engineFactory).setText(s.getSource()).renderToStringList());
			if (!comp.compile())
			{
			    log.error("PlantUML compilation failed:\n{}", comp.getLog().stream().collect(joining("\n")));
			    throw new IllegalStateException("PlantUML compilation failed:\n" + comp.getLog().stream().collect(joining("\n")));
			}
res = comp.getOutput();
		    }
			break;

					    case GNUPLOT: {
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
				   }));
	    log.info("Prepared {} image(s), {} listing(s)", images.size(), listings.size());
	    final var tr = new TexTranslator(engineFactory, c);
	    final var mainSource = tr.translate();
	    if (args.debugDir != null)
{
    final var debugDir = Paths.get(args.debugDir);
    createDirectories(debugDir);
    writeTextFile(debugDir.resolve("main.tex"), mainSource);
    for(var e: images.entrySet())
    {
	try (final var os = newOutputStream(debugDir.resolve(e.getKey()))) {
	    try (final var is = new ByteArrayInputStream(e.getValue())) {
		IOUtils.copy(is, os);
	    }
	    os.flush();
	}
    }
    }

	    final var comp = new PdfLatex(new LocalCompiler(), mainSource, images, listings);
final var res = comp.compile();
if (!res)
{
    log.error("Publication compilation failed: {}", comp.getLog().stream().collect(joining("\n")));
    throw  new IllegalStateException("Compilation failed");
}
	    final var outFileName = c.getOutFile() != null && !c.getOutFile().trim().isEmpty() ? c.getOutFile().trim() : "out.pdf";
	    final var outFile = outDir.resolve(outFileName);
	    log.info("Writing {}", outFile.toString());
	    final var is = new ByteArrayInputStream(comp.getOutput());
	    try (final var os = newOutputStream(outFile)) {
		IOUtils.copy(is, os);
		os.flush();
	    }
	    	        }

    static private boolean isAutoCollected(Path p, Pattern pat)
    {
	for(var s: readTextFile(p))
	{
	    final var m = pat.matcher(s);
	    if (m.find())
		return true;
	}
	return false;
    }
}

