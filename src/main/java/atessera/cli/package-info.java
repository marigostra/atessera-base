// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

/**
 * Command-line interface for Alpha Tessera Base.
 *
 * <p>This package contains the headless entry point used by CI/CD pipelines
 * to compile scientific publications and presentations. {@link
 * atessera.cli.Main} is the application launcher. {@link atessera.cli.Args}
 * defines the primary {@code publ} and {@code pres} subcommands through
 * JCommander. {@link atessera.cli.Publication} implements the {@code publ}
 * publication compilation workflow, and {@link atessera.cli.Presentation}
 * implements the {@code pres} presentation compilation workflow.</p>
 */
package atessera.cli;

