/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.text.DecimalFormat;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import sqlancer.transformations.Transformation;

public class RoundDoubleConstant
extends Transformation {
    private Set<String> doubleValueCollector;
    private String currentString;
    private static final int ROUND_LENGTH = 3;
    private DecimalFormat decimalFormat;

    public RoundDoubleConstant() {
        super("round double constant values");
    }

    @Override
    public boolean init(String sql) {
        super.init(sql);
        this.decimalFormat = new DecimalFormat("#." + "#".repeat(3));
        this.currentString = sql;
        this.doubleValueCollector = new HashSet<String>();
        String regex = "\\b-?\\d+\\.\\d+\\b";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(sql);
        while (matcher.find()) {
            String matchedText = matcher.group();
            String decimalPart = matchedText.replaceAll("\\d+\\.", "");
            int decimalPlaces = decimalPart.length();
            if (decimalPlaces <= 3) continue;
            this.doubleValueCollector.add(matchedText);
        }
        return true;
    }

    @Override
    public void apply() {
        for (String doubleValue : this.doubleValueCollector) {
            double targetNumber = Double.parseDouble(doubleValue);
            String roundedNumberStr = this.decimalFormat.format(targetNumber);
            String replacement = this.currentString.replace(doubleValue, roundedNumberStr);
            String original = this.currentString;
            this.tryReplace(null, original, replacement, (p, r) -> {
                this.currentString = r;
            });
        }
        super.apply();
    }

    @Override
    protected void onStatementChanged() {
        if (this.statementChangedHandler != null) {
            this.statementChangedHandler.accept(this.currentString);
        }
    }
}

