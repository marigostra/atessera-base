// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.cli;

/**
 * Application entry point for the Alpha Tessera Base command-line tool.
 *
 * <p>This class parses the command-line arguments through {@link Args},
 * selects the requested subcommand, and delegates the actual work to either
 * {@link Presentation} for {@code pres}, {@link Publication} for
 * {@code publ}, or {@link Html} for {@code html}. The process exits with
 * the code returned by the selected subcommand, or with {@code 1} when
 * argument parsing fails or an unexpected error occurs.</p>
 */
public class Main
{
    /**
     * Runs the Alpha Tessera Base command-line tool.
     *
     * @param cmd the raw command-line arguments
     */
    public static void main(String[] cmd)
    {
        try
        {
            final var args = Args.parse(cmd);
            switch(args.command)
            {
            case "pres":
                System.exit(new Presentation(args.presentation).run());
                break;
            case "publ":
                System.exit(new Publication(args.publication).run());
                break;
            case "html":
                System.exit(new Html(args.html).run());
                break;
            }
        }
        catch(com.beust.jcommander.ParameterException ex)
        {
            System.err.println("ERROR: atessera: " + ex.getMessage());
            System.exit(1);
        }
        catch(Exception e)
        {
            e.printStackTrace();
            System.exit(1);
        }
    }
}

