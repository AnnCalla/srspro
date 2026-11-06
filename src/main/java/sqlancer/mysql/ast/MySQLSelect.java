/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import java.util.Collections;
import java.util.List;
import sqlancer.common.ast.SelectBase;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLSelect
extends SelectBase<MySQLExpression>
implements MySQLExpression {
    private SelectType fromOptions = SelectType.ALL;
    private List<String> modifiers = Collections.emptyList();

    public void setSelectType(SelectType fromOptions) {
        this.setFromOptions(fromOptions);
    }

    public SelectType getFromOptions() {
        return this.fromOptions;
    }

    public void setFromOptions(SelectType fromOptions) {
        this.fromOptions = fromOptions;
    }

    public void setModifiers(List<String> modifiers) {
        this.modifiers = modifiers;
    }

    public List<String> getModifiers() {
        return this.modifiers;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        return null;
    }

    public static enum SelectType {
        DISTINCT,
        ALL,
        DISTINCTROW;

    }
}

