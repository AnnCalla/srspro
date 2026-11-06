/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresPOSIXRegularExpression
implements PostgresExpression {
    private PostgresExpression string;
    private PostgresExpression regex;
    private POSIXRegex op;

    public PostgresPOSIXRegularExpression(PostgresExpression string, PostgresExpression regex, POSIXRegex op) {
        this.string = string;
        this.regex = regex;
        this.op = op;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        return null;
    }

    public PostgresExpression getRegex() {
        return this.regex;
    }

    public PostgresExpression getString() {
        return this.string;
    }

    public POSIXRegex getOp() {
        return this.op;
    }

    public static enum POSIXRegex implements BinaryOperatorNode.Operator
    {
        MATCH_CASE_SENSITIVE("~"),
        MATCH_CASE_INSENSITIVE("~*"),
        NOT_MATCH_CASE_SENSITIVE("!~"),
        NOT_MATCH_CASE_INSENSITIVE("!~*");

        private String repr;

        private POSIXRegex(String repr) {
            this.repr = repr;
        }

        public String getStringRepresentation() {
            return this.repr;
        }

        public static POSIXRegex getRandom() {
            return Randomly.fromOptions(POSIXRegex.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.toString();
        }
    }
}

