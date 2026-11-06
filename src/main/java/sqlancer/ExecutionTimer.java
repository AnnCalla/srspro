/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

public final class ExecutionTimer {
    private long startTime;
    private long endTime;

    public ExecutionTimer start() {
        this.startTime = System.currentTimeMillis();
        return this;
    }

    public ExecutionTimer end() {
        this.endTime = System.currentTimeMillis();
        return this;
    }

    public String asString() {
        long timeMillis = this.endTime - this.startTime;
        return timeMillis + "ms";
    }
}

