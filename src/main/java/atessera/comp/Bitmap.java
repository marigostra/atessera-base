// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.comp;

import java.util.*;

import static java.util.Objects.*;

public final class Bitmap
{
    private final Compiler compiler;
    private byte[] source;
    private String extension;
    private byte[] output;
    private List<String> log;
    private List<List<String>> rawOutput, rawErrorOutput;
    private String stackTrace;
    
    public Bitmap(Compiler compiler, byte[] source, String extension)
    {
	this.compiler = requireNonNull(compiler, "compiler can't be null");
	this.source = requireNonNull(source, "source can't be null");
	this.extension = requireNonNull(extension, "extension can't be null");
    }

    public boolean compile()
    {
	final var task = new CompilationTask();
	task.setCommands(List.of(
				 "convert main." + extension + " main.pdf",
				 				 "pdfcrop main.pdf"
				 ));
	task.setTextSources(new HashMap<>());
			 task.setBinarySources(new HashMap<>());
			 task.getBinarySources().put("main." + extension, source);
			 task.setSaveTextFilesOnFailure(Collections.emptyList());
	task.setSaveBinaryFilesOnSuccess(List.of("main-crop.pdf"));
	task.setSaveTextFilesOnSuccess(Collections.emptyList());
	final var res = compiler.compile(task);
	rawOutput = res.getOutput();
	rawErrorOutput = res.getErrorOutput();
	if (res.getExitCode() == 0)
	{
	    final var b = res.getBinaryOutputFiles().get("main-crop.pdf");
	    if (b == null)
		throw new IllegalStateException("No main-crop.pdf in metapost output with exit code equal to zero");
	    output = b;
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
     * Returns the compiled cropped PDF figure.
     *
     * @return the PDF as a byte array, or {@code null} if compilation has
     *         not been run or was unsuccessful
     */
    public byte[] getOutput()
    {
	return output;
    }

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
