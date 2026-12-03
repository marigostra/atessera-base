// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.comp;

import java.util.*;

import static java.util.Objects.*;

public final class PlantUml
{
    private final Compiler compiler;
    private List<String> source, svgOut, log;
    private byte[] output;
    private List<List<String>> rawOutput, rawErrorOutput;
    private String stackTrace;
    
    public PlantUml(Compiler compiler, List<String> source)
    {
	this.compiler = requireNonNull(compiler, "compiler can't be null");
	this.source = requireNonNull(source, "source can't be null");
    }

    public boolean compile()
    {
	final var task = new CompilationTask();
	task.setCommands(List.of(
				 "plantuml -tsvg src.uml",
				 "rsvg-convert  -f pdf -o uml.pdf src.svg",
				 "cp uml.pdf uml-crop.pdf"
				 ));
	task.setTextSources(new HashMap<>());
	task.getTextSources().put("src.uml", source);
	task.setBinarySources(new HashMap<>());
	task.setSaveTextFilesOnFailure(Collections.emptyList());
	task.setSaveBinaryFilesOnSuccess(List.of("uml-crop.pdf"));
	task.setSaveTextFilesOnSuccess( List.of("src.svg"));
	final var res = compiler.compile(task);
	rawOutput = res.getOutput();
	rawErrorOutput = res.getErrorOutput();
	if (res.getExitCode() == 0)
	{
	    final var b = res.getBinaryOutputFiles().get("uml-crop.pdf");
	    if (b == null)
		throw new IllegalStateException("No uml-crop.pdf in plantuml output with exit code equal to zero");
	    output = b;
	    	    final var s = res.getTextOutputFiles().get("src.svg");
	    if (s == null)
		throw new IllegalStateException("No src.svg in plantuml output with exit code equal to zero");
	    svgOut = s;
	    return true;
	}
	if (res.getExitCode() > 0)
	{
	    if (rawErrorOutput.isEmpty())
		throw new IllegalStateException("Empty raw error output");
	    log = rawErrorOutput.get(rawErrorOutput.size() - 1);
	    return false;
	}
	stackTrace = res.getStackTrace();
	return false;
    }
    
    /**
     * Returns the compiled cropped PDF UML image.
     *
     * @return the PDF as a byte array, or {@code null} if compilation has
     *         not been run or was unsuccessful
     */
    public byte[] getOutput()
    {
	return output;
    }

    //TODO: Javadoc
    public List<String> getSvg()
    {
	return svgOut;
    }

    /**
     * Returns the last block of stderr after a failed compilation.
     *
     * @return the error output as a list of lines, or {@code null} if no
     *         error was captured
     */
    public List<String> getLog()
    {
	return log;
    }

    /**
     * Returns the raw stdout captured from each command in the pipeline.
     *
     * @return an unmodifiable view of the captured stdout, or {@code null}
     *         before compilation
     */
    public List<List<String>> getRawOutput()
    {
	return rawOutput;
    }

    /**
     * Returns the raw stderr captured from each command in the pipeline.
     *
     * @return an unmodifiable view of the captured stderr, or {@code null}
     *         before compilation
     */
    public List<List<String>> getRawErrorOutput()
    {
	return rawErrorOutput;
    }

    /**
     * Returns the stack trace if an internal exception occurred during
     * compilation.
     *
     * @return the stack trace as a string, or {@code null} if no exception
     *         was thrown
     */
    public String getStackTrace()
    {
	return stackTrace;
    }
}
