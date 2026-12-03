// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.templ;

import java.util.*;
import static java.util.Objects.*;
import static java.util.stream.Collectors.*;

/**
 * Velocity template for generating PlantUML diagrams.
 *
 * <p>This class populates the {@code plantuml.vm} template with the plot
 * commands, producing an executable PlantUML script. The resulting script
 * can be compiled with {@link atessera.comp.PlantUml PlantUml}.</p>
 *
 * <p>Typical usage:</p>
 *
 * <pre>{@code
 * PlantUmlTemplate t = new PlantUmlTemplate(factory);
 * t.setText(plantUmlCommands);
 * List<String> puSource = t.renderToStringList();
 * }</pre>
 *
 * @see Base
 * @see atessera.comp.PlantUml
 */
public final class PlantUmlTemplate extends Base
{
    /**
     * Constructs a new PlantUML template.
     *
     * @param engineFactory the factory for obtaining a Velocity engine,
     *                      must not be {@code null}
     * @throws org.apache.velocity.exception.ResourceNotFoundException if
     *         {@code plantuml.vm} cannot be loaded
     */
    public PlantUmlTemplate(EngineFactory engineFactory)
    {
	super(engineFactory, "plantuml.vm");
    }

    /**
     * Sets the PlantUML commands.
     *
     * @param text the PlantUML script lines; may be {@code null} or empty
     * @return this template (for fluent chaining)
     */
    public PlantUmlTemplate setText(List<String> text)
    {
	context.put("TEXT", requireNonNullElse(text, new ArrayList<String>()).stream().collect(joining("\n")));
	return this;
    }
}
