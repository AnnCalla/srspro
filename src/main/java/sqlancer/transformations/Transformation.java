/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class Transformation {
    private static Supplier<Boolean> bugJudgement;
    private static long reduceSteps;
    protected boolean isChanged;
    protected String current;
    protected String desc = "";
    protected Consumer<String> statementChangedHandler;

    public Transformation(String desc) {
        this.desc = desc;
    }

    protected Transformation() {
    }

    public static void setBugJudgement(Supplier<Boolean> judgement) {
        bugJudgement = judgement;
    }

    public String toString() {
        return this.desc;
    }

    public boolean init(String sql) {
        this.isChanged = false;
        return true;
    }

    public <P, T> boolean tryRemove(P parent, T target, BiConsumer<P, T> setter) {
        setter.accept(parent, null);
        this.onStatementChanged();
        if (!this.bugStillTriggers()) {
            setter.accept(parent, target);
            this.onStatementChanged();
            return false;
        }
        ++reduceSteps;
        this.isChanged = true;
        return true;
    }

    public <P, T> boolean tryReplace(P parent, T original, T vari, BiConsumer<P, T> setter) {
        setter.accept(parent, vari);
        this.onStatementChanged();
        if (!this.bugStillTriggers()) {
            setter.accept(parent, original);
            this.onStatementChanged();
            return false;
        }
        ++reduceSteps;
        this.isChanged = true;
        return true;
    }

    public <P, T> void tryRemoveElms(P parent, List<T> elms, BiConsumer<P, List<T>> setter) {
        boolean observeChange;
        do {
            observeChange = false;
            for (int i = elms.size() - 1; i >= 0; --i) {
                ArrayList<T> reducedElms = new ArrayList<T>(elms);
                reducedElms.subList(i, i + 1).clear();
                setter.accept(parent, reducedElms);
                this.onStatementChanged();
                if (!this.bugStillTriggers()) continue;
                elms = reducedElms;
                this.onStatementChanged();
                observeChange = true;
            }
            this.isChanged |= observeChange;
            setter.accept(parent, elms);
            ++reduceSteps;
            this.onStatementChanged();
        } while (observeChange);
    }

    public boolean bugStillTriggers() {
        try {
            return bugJudgement.get();
        }
        catch (Exception exception) {
            return false;
        }
    }

    public void apply() {
        this.isChanged = false;
    }

    public boolean changed() {
        return this.isChanged;
    }

    public static long getReduceSteps() {
        return reduceSteps;
    }

    protected void onStatementChanged() {
    }

    public void setStatementChangedCallBack(Consumer<String> statementChangedHandler) {
        this.statementChangedHandler = statementChangedHandler;
    }
}

