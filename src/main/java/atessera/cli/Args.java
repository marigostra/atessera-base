// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package scigineatessera.cli;

import java.util.*;
import com.beust.jcommander.*;

public final class Args
{
    String command;
    final Publication publication = new Publication();
        final Presentation presentation = new Presentation();

            @Parameters(
	commandNames = { "publ" },
	commandDescription = "Compile a publication")
    static final class Publication
    {
	@Parameter(
	    names = { "--out", "-o" },
	    description = "The output directory",
	    	    arity = 1,
	    required = false)
	String outDir;

		@Parameter(
	    names = { "--debug" },
	    description = "Create a directory with debug files",
	    	    arity = 1,
	    required = false)
	String debugDir;

	@Parameter(
	    names = { "--templ", "-t" },
	    description = "Use the given template",
	    arity = 1,
	    required = true)
	String templ;

		@Parameter(
	    names = { "--dir", "-d" },
	    description = "Use directory loader",
	    required = false)
	boolean dirLoader;

		@Parameter(
	    names = { "--scan", "-s" },
	    description = "Search the files containing the given regexp to compile",
	    arity = 1,
	    required = false)
	String scan;

	@Parameter(
	    description = "FILE1 []FILE2 [...]",
	    variableArity = true,
	    required = true)
	List<String> files;
    }

        @Parameters(
	commandNames = { "pres" },
	commandDescription = "Compile a presentation")
    static final class Presentation
    {
	@Parameter(
	    names = { "--out", "-o" },
	    description = "The output directory",
	    arity = 1,
	    required = false)
	String outDir;

		@Parameter(
	    names = { "--generated", "-g" },
	    description = "Save the generated latex source and corresponding PDFs",
	    arity = 1,
	    required = false)
	boolean saveLatex;

	@Parameter(
	    names = { "--final", "-f" },
	    description = "The file with the final frame",
	    arity = 1,
	    required = false)
	String finalFrame;
    
		@Parameter(
	    names = { "--local-final", "-l" },
	    description = "The name of the file with the local final frame (checked in the directory of the presentation)",
	    arity = 1,
	    required = false)
	String localFinalFrame;

		@Parameter(
	    names = { "--include-image", "-i" },
	    description = "Precompile the image to make it available for all presentations",
	    variableArity = true,
	    required = false)
	List<String> includeImages;

			@Parameter(
	    names = { "--images-dir", "-d" },
	    description = "Include the directory to the list of search path for images",
	    variableArity = true,
	    required = false)
	List<String> imagesDirs;

	@Parameter(
	    names = { "--templ", "-t" },
	    description = "Use the given template",
	    arity = 1,
	    required = false)
	String templ;

		@Parameter(
	    names = { "--footline", "-F" },
	    description = "Set the footline text",
	    arity = 1,
	    required = false)
	String footline;

			@Parameter(
	    names = { "--default-author", "-A" },
	    description = "Set the default author name",
	    arity = 1,
	    required = false)
	String defaultAuthors;

				@Parameter(
	    names = { "--default-institute", "-I" },
	    description = "Set the default institute name",
	    arity = 1,
	    required = false)
	String defaultInstitute;

		@Parameter(
	    names = { "--scan", "-s" },
	    description = "Search the files containing the given regexp to compile",
	    arity = 1,
	    required = false)
	String scan;

	@Parameter(
	    description = "FILE1 []FILE2 [...]",
	    variableArity = true,
	    required = true)
	List<String> files;
    }

    @Parameter(
	names = {"-h", "--help"},
	description = "Print the help screen and exit",
	help = true,
	required = false)
    boolean help;

    static Args parse(String[] args)
    {
	final var a = new Args();
	JCommander cmd = JCommander.newBuilder()
	.addObject(a)
					    .addCommand(a.publication)
	.addCommand(a.presentation)
	.build();
	cmd.parse(args);
	a.command = cmd.getParsedCommand();
	if (a.help || a.command == null || a.command.trim().isEmpty())
	{
	    cmd.usage();
	    System.exit(0);
	}
	return a;
    }
}
