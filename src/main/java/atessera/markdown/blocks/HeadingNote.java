// SPDX-License-Identifier: BUSL-1.1
// Copyright 2024-2026 Michael Pozhidaev <msp@luwrain.org>

package atessera.markdown.blocks;

import org.commonmark.node.CustomBlock;
import lombok.*;

@Data
@AllArgsConstructor
@EqualsAndHashCode(callSuper=false)
public final class HeadingNote extends CustomBlock
{
    public enum Type {CENTER, LEVEL1, LEVEL2, LEVEL3, NEW_PAGE};

    private Type type;
    }
