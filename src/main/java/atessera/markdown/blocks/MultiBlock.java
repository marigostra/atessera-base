// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.blocks;

import java.util.regex.*;
import lombok.*;
import org.commonmark.node.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper=false)
public class MultiBlock extends CustomBlock
{
static private final Pattern
    PAT_COL_WIDTH = Pattern.compile("^\\[([0-9]{2})%\\]$");
    
    private String label, type, caption;

    public boolean isColumns()
    {
	return type != null && type.equals("[||]");
    }

        public boolean isAlert()
    {
	return type != null && type.equals("[!]");
    }

    public int getColWidth()
    {
	if (type == null)
	    return -1;
	final var m = PAT_COL_WIDTH.matcher(type);
	if (!m.find())
	    return -1;
	try {
	    final int res = Integer.parseInt(m.group(1));
	    if (res < 1)
		return -1;
	    if (res > 99)
		return -1;
	    return res;
	}
	catch(NumberFormatException ex)
	{
	    return -1;
	}
    }

    public boolean isFigure()
    {
	return type != null && type.equalsIgnoreCase("[fig]");
    }

        public boolean isExample()
    {
	return type != null && type.equalsIgnoreCase("[ex]");
    }
}
