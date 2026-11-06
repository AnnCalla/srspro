/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.query;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class ExpectedErrors {
    private final Set<String> errors = new HashSet<String>();
    private final List<Pattern> regexes = new ArrayList<Pattern>();

    public ExpectedErrors add(String error) {
        if (error == null) {
            throw new IllegalArgumentException();
        }
        this.errors.add(error);
        return this;
    }

    public ExpectedErrors addRegex(Pattern errorPattern) {
        if (errorPattern == null) {
            throw new IllegalArgumentException();
        }
        this.regexes.add(errorPattern);
        return this;
    }

    public ExpectedErrors addAll(Collection<String> list) {
        this.errors.addAll(list);
        return this;
    }

    public ExpectedErrors addAllRegexes(Collection<Pattern> list) {
        if (list == null) {
            throw new IllegalArgumentException();
        }
        this.regexes.addAll(list);
        return this;
    }

    public static ExpectedErrors from(String ... errors) {
        ExpectedErrors expectedErrors = new ExpectedErrors();
        for (String error : errors) {
            expectedErrors.add(error);
        }
        return expectedErrors;
    }

    public boolean errorIsExpected(String error) {
        if (error == null) {
            throw new IllegalArgumentException();
        }
        for (String s : this.errors) {
            if (!error.contains(s)) continue;
            return true;
        }
        for (Pattern p : this.regexes) {
            if (!p.matcher(error).find()) continue;
            return true;
        }
        return false;
    }
}

