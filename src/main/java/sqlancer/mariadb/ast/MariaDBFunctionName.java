/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.Randomly;

public enum MariaDBFunctionName {
    BITCOUNT("BIT_COUNT", 1, new FunctionAttribute[0]),
    LENGTH("LENGTH", 1, new FunctionAttribute[0]),
    LENGTHB("LENGTHB", 1, new FunctionAttribute[0]),
    LOCATE1("LOCATE", 2, new FunctionAttribute[0]),
    LOCATE2("LOCATE", 3, new FunctionAttribute[0]),
    ORD("ORD", 1, new FunctionAttribute[0]),
    TRIM("TRIM", 1, new FunctionAttribute[0]),
    UNCOMPRESSED_LENGTH("UNCOMPRESSED_LENGTH", 1, new FunctionAttribute[0]);

    String functionName;
    private List<FunctionAttribute> functionAttributes;
    private int nrArgs;

    private MariaDBFunctionName(String functionName, int nrArgs, FunctionAttribute ... functionAttributes) {
        this.functionName = functionName;
        this.nrArgs = nrArgs;
        this.functionAttributes = new ArrayList<FunctionAttribute>(Arrays.asList(functionAttributes));
    }

    public String getFunctionName() {
        return this.functionName;
    }

    public int getNrArgs() {
        return this.nrArgs;
    }

    public List<FunctionAttribute> getFunctionAttributes() {
        return this.functionAttributes;
    }

    public boolean isVariadic() {
        return this.functionAttributes.stream().anyMatch(p -> p == FunctionAttribute.VARIADIC);
    }

    public static MariaDBFunctionName getRandom() {
        return Randomly.fromOptions(MariaDBFunctionName.values());
    }

    static enum FunctionAttribute {
        VARIADIC;

    }
}

