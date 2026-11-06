/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import sqlancer.transformations.Transformation;

public class JSQLParserBasedTransformation
extends Transformation {
    protected Statement statement;

    public JSQLParserBasedTransformation(String desc) {
        super(desc);
    }

    @Override
    protected void onStatementChanged() {
        if (this.statementChangedHandler != null) {
            this.statementChangedHandler.accept(this.statement.toString());
        }
    }

    @Override
    public boolean init(String sql) {
        this.current = sql;
        try {
            this.statement = CCJSqlParserUtil.parse((String)this.current);
        }
        catch (Exception e) {
            return false;
        }
        return true;
    }
}

