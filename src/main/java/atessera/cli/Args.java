// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.cli;

import java.util.*;
import com.beust.jcommander.*;

/**
 * Command-line arguments for the Alpha Tessera Base tool.
 * <p>
 * Uses JCommander for parsing and supports three subcommands:
 * {@code publ} for compiling publications, {@code pres} for
 * compiling presentations, and {@code html} for generating HTML.
 * </p>
 */
public final class Args
{
    /** The parsed command name ({@code "publ"}, {@code "pres"}, or {@code "html"}). */
    String command;

    /** Publication subcommand parameters. */
    final Publication publication = new Publication();

    /** Presentation subcommand parameters. */
    final Presentation presentation = new Presentation();

    /** HTML generation subcommand parameters. */
    final Html html = new Html();

    /**
     * Parameters for the {@code publ} subcommand.
     */
    @Parameters(
        commandNames = { "publ" },
        commandDescription = "Compile a publication")
    static final class Publication
    {
        /** The output directory. */
        @Parameter(
            names = { "--out", "-o" },
            description = "The output directory",
            arity = 1,
            required = false)
        String outDir;

        /** The debug directory path. */
        @Parameter(
            names = { "--debug" },
            description = "Create a directory with debug files",
            arity = 1,
            required = false)
        String debugDir;

        /** The template to use. */
        @Parameter(
            names = { "--templ", "-t" },
            description = "Use the given template",
            arity = 1,
            required = false)
        String templ;

        /** Whether to use directory loader. */
        @Parameter(
            names = { "--dir", "-d" },
            description = "Use directory loader",
            required = false)
        boolean dirLoader;

        /** The regexp to scan files for compilation. */
        @Parameter(
            names = { "--scan", "-s" },
            description = "Search the files containing the given regexp to compile",
            arity = 1,
            required = false)
        String scan;

        /** The list of input files. */
        @Parameter(
            description = "FILE1 []FILE2 [...]",
            variableArity = true,
            required = true)
        List<String> files;
    }

    /**
     * Parameters for the {@code pres} subcommand.
     * <p>
     * The {@code pres} command compiles a Beamer presentation from one or more
     * presentation source files. Global options configure output paths,
     * templates, final frames, image handling and default metadata; remaining
     * non-option arguments are treated as input files.
     * </p>
     */
    @Parameters(
        commandNames = { "pres" },
        commandDescription = "Compile a presentation")
    static final class Presentation
    {
        /** The output directory. */
        @Parameter(
            names = { "--out", "-o" },
            description = "The output directory",
            arity = 1,
            required = false)
        String outDir;

        /** Whether to save the generated LaTeX source and corresponding PDFs. */
        @Parameter(
            names = { "--generated", "-g" },
            description = "Save the generated latex source and corresponding PDFs",
            arity = 1,
            required = false)
        boolean saveLatex;

        /** The file containing the final frame. */
        @Parameter(
            names = { "--final", "-f" },
            description = "The file with the final frame",
            arity = 1,
            required = false)
        String finalFrame;

        /** The local final frame file name, checked next to each presentation. */
        @Parameter(
            names = { "--local-final", "-l" },
            description = "The name of the file with the local final frame (checked in the directory of the presentation)",
            arity = 1,
            required = false)
        String localFinalFrame;

        /** Images to precompile and make available to all presentations. */
        @Parameter(
            names = { "--include-image", "-i" },
            description = "Precompile the image to make it available for all presentations",
            variableArity = true,
            required = false)
        List<String> includeImages;

        /** Additional directories to search for referenced images. */
        @Parameter(
            names = { "--images-dir", "-d" },
            description = "Include the directory to the list of search path for images",
            variableArity = true,
            required = false)
        List<String> imagesDirs;

        /** The template to use. */
        @Parameter(
            names = { "--templ", "-t" },
            description = "Use the given template",
            arity = 1,
            required = false)
        String templ;

        /** The footline text. */
        @Parameter(
            names = { "--footline", "-F" },
            description = "Set the footline text",
            arity = 1,
            required = false)
        String footline;

        /** The default author name. */
        @Parameter(
            names = { "--default-author", "-A" },
            description = "Set the default author name",
            arity = 1,
            required = false)
        String defaultAuthors;

        /** The default institute name. */
        @Parameter(
            names = { "--default-institute", "-I" },
            description = "Set the default institute name",
            arity = 1,
            required = false)
        String defaultInstitute;

        /** The regexp used to scan files for compilation. */
        @Parameter(
            names = { "--scan", "-s" },
            description = "Search the files containing the given regexp to compile",
            arity = 1,
            required = false)
        String scan;

        /** The list of input files. */
        @Parameter(
            description = "FILE1 []FILE2 [...]",
            variableArity = true,
            required = true)
        List<String> files;
    }

    /**
     * Parameters for the {@code html} subcommand.
     * <p>
     * The {@code html} command generates HTML chapter files from a
     * publication. It mirrors the publication input handling of the
     * {@code publ} command: a directory loader or single publication files
     * may be used, with optional scanning of files by a regular expression.
     * </p>
     */
    @Parameters(
        commandNames = { "html" },
        commandDescription = "Generate HTML for a publication")
    static final class Html
    {
        /** The output directory. */
        @Parameter(
            names = { "--out", "-o" },
            description = "The output directory",
            arity = 1,
            required = false)
        String outDir;

        /** The template to use. */
        @Parameter(
            names = { "--templ", "-t" },
            description = "Use the given template",
            arity = 1,
            required = false)
        String templ;

        /** Whether to use directory loader. */
        @Parameter(
            names = { "--dir", "-d" },
            description = "Use directory loader",
            required = false)
        boolean dirLoader;

        /** The regexp to scan files for generation. */
        @Parameter(
            names = { "--scan", "-s" },
            description = "Search the files containing the given regexp to generate HTML",
            arity = 1,
            required = false)
        String scan;

        /** The list of input files. */
        @Parameter(
            description = "FILE1 []FILE2 [...]",
            variableArity = true,
            required = true)
        List<String> files;
    }

    /** Whether to print the help screen and exit. */
    @Parameter(
        names = {"-h", "--help"},
        description = "Print the help screen and exit",
        help = true,
        required = false)
    boolean help;

    /**
     * Parses command-line arguments.
     *
     * @param args the command-line arguments
     * @return the parsed {@link Args} instance
     */
    static Args parse(String[] args)
    {
        final var a = new Args();
        JCommander cmd = JCommander.newBuilder()
            .addObject(a)
            .addCommand(a.publication)
            .addCommand(a.presentation)
            .addCommand(a.html)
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

