
package atessera.markdown.node;

// To make \~, \< and \> in latex

import lombok.*;
import org.commonmark.node.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper=false)
public class PlainString extends CustomNode
{
    private String literal;

    @Override public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    @Override protected String toStringAttributes()
    {
        return "literal=" + literal;
    }
}
