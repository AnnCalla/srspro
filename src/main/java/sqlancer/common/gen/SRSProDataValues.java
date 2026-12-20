/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import sqlancer.Randomly;

public final class SRSProDataValues {
    private SRSProDataValues() {
    }

    public static int validateProbability(int probability) {
        if (probability < 0 || probability > 100) {
            throw new IllegalArgumentException("--srs-data-pool-probability must be in 0..100");
        }
        return probability;
    }

    public static String choose(Randomly randomly, int probability, String type) {
        SRSProDataValues.validateProbability(probability);
        if (probability == 0 || randomly.getInteger(0, 100) >= probability) {
            return null;
        }
        switch (type) {
            case "INT": 
            case "FLOAT": 
            case "REAL": 
            case "DOUBLE": 
            case "DECIMAL": {
                return Randomly.fromOptions("NULL", "0", "0", "1", "1", "2", "10", "100");
            }
            case "VARCHAR": 
            case "TEXT": {
                return Randomly.fromOptions("NULL", "''", "'a'", "'a'", "'A'", "' '", "'0'", "'1'");
            }
            case "BOOLEAN": {
                return Randomly.fromOptions("NULL", "TRUE", "FALSE");
            }
        }
        return null;
    }
}

