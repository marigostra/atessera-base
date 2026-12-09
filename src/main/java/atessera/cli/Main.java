// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.cli;

public class Main
{
    public static void main(String[] cmd)
    {
	try {
	    final var args = Args.parse(cmd);
	    switch(args.command)
	    {
	    case "pres":
		System.exit(new Presentation(args.presentation).run());
		break;
			    case "publ":
		System.exit(new Publication(args.publication).run());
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
