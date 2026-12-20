/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class SRSProStatistics {
    private static final Map<String, SRSProStatistics> INSTANCES = new ConcurrentHashMap<String, SRSProStatistics>();
    private final String dbms;
    private final Map<Integer, Counts> rules = new ConcurrentHashMap<Integer, Counts>();
    private final AtomicLong nextReport = new AtomicLong(System.nanoTime() + TimeUnit.SECONDS.toNanos(60L));

    private SRSProStatistics(String dbms) {
        this.dbms = dbms;
        Runtime.getRuntime().addShutdownHook(new Thread(this::report, dbms + "-srs-statistics"));
    }

    public static SRSProStatistics process(String dbms) {
        return INSTANCES.computeIfAbsent(dbms, SRSProStatistics::new);
    }

    public Attempt start() {
        return new Attempt();
    }

    public void finish(Attempt attempt, Outcome outcome) {
        Counts counts = this.rules.computeIfAbsent(attempt.rule, ignored -> new Counts());
        counts.add(attempt, outcome);
        long now = System.nanoTime();
        long due = this.nextReport.get();
        if (now >= due && this.nextReport.compareAndSet(due, now + TimeUnit.SECONDS.toNanos(60L))) {
            this.report();
        }
    }

    public synchronized void report() {
        System.err.print(this.snapshot());
    }

    public synchronized String snapshot() {
        StringBuilder report = new StringBuilder();
        TreeMap<Integer, Counts> ordered = new TreeMap<Integer, Counts>(this.rules);
        for (Map.Entry entry : ordered.entrySet()) {
            Counts c = (Counts)entry.getValue();
            report.append(String.format("SRS_STATS dbms=%s rule=%d completed=%d skipped=%d failed=%d baselineQueries=%d nativeQueries=%d baselineRows=%d nativeRows=%d baselineEmpty=%d nativeEmpty=%d nativeAttempts=%d nativeEffective=%d baselineMillis=%d nativeMillis=%d totalMillis=%d skipReasons=%s nativeSkipReasons=%s%n", this.dbms, entry.getKey(), c.completed.get(), c.skipped.get(), c.failed.get(), c.baselineQueries.get(), c.nativeQueries.get(), c.baselineRows.get(), c.nativeRows.get(), c.baselineEmptyResults.get(), c.nativeEmptyResults.get(), c.nativeAttempts.get(), c.nativeEffective.get(), TimeUnit.NANOSECONDS.toMillis(c.baselineNanos.get()), TimeUnit.NANOSECONDS.toMillis(c.nativeNanos.get()), TimeUnit.NANOSECONDS.toMillis(c.nanos.get()), new TreeMap<String, Long>(c.skipReasons), new TreeMap<String, Long>(c.nativeSkipReasons)));
        }
        return report.toString();
    }

    private static final class Counts {
        final AtomicLong completed = new AtomicLong();
        final AtomicLong skipped = new AtomicLong();
        final AtomicLong failed = new AtomicLong();
        final AtomicLong baselineQueries = new AtomicLong();
        final AtomicLong nativeQueries = new AtomicLong();
        final AtomicLong baselineRows = new AtomicLong();
        final AtomicLong nativeRows = new AtomicLong();
        final AtomicLong baselineEmptyResults = new AtomicLong();
        final AtomicLong nativeEmptyResults = new AtomicLong();
        final AtomicLong baselineNanos = new AtomicLong();
        final AtomicLong nativeNanos = new AtomicLong();
        final AtomicLong nativeAttempts = new AtomicLong();
        final AtomicLong nativeEffective = new AtomicLong();
        final AtomicLong nanos = new AtomicLong();
        final Map<String, Long> skipReasons = new ConcurrentHashMap<String, Long>();
        final Map<String, Long> nativeSkipReasons = new ConcurrentHashMap<String, Long>();

        private Counts() {
        }

        void add(Attempt attempt, Outcome outcome) {
            switch (outcome) {
                case COMPLETED: {
                    this.completed.incrementAndGet();
                    break;
                }
                case SKIPPED: {
                    this.skipped.incrementAndGet();
                    this.skipReasons.merge(attempt.skipReason == null ? "UNSPECIFIED" : attempt.skipReason, 1L, Long::sum);
                    break;
                }
                case FAILED: {
                    this.failed.incrementAndGet();
                    break;
                }
                default: {
                    throw new AssertionError((Object)outcome);
                }
            }
            this.baselineQueries.addAndGet(attempt.baselineQueries);
            this.nativeQueries.addAndGet(attempt.nativeQueries);
            this.baselineRows.addAndGet(attempt.baselineRows);
            this.nativeRows.addAndGet(attempt.nativeRows);
            this.baselineEmptyResults.addAndGet(attempt.baselineEmptyResults);
            this.nativeEmptyResults.addAndGet(attempt.nativeEmptyResults);
            this.baselineNanos.addAndGet(attempt.baselineNanos);
            this.nativeNanos.addAndGet(attempt.nativeNanos);
            this.nativeAttempts.addAndGet(attempt.nativeAttempts);
            this.nativeEffective.addAndGet(attempt.nativeEffective);
            attempt.nativeSkipReasons.forEach((reason, count) -> this.nativeSkipReasons.merge((String)reason, (Long)count, Long::sum));
            this.nanos.addAndGet(System.nanoTime() - attempt.started);
        }
    }

    public static final class Attempt {
        private final long started = System.nanoTime();
        private int rule = -1;
        private long baselineQueries;
        private long nativeQueries;
        private long baselineRows;
        private long nativeRows;
        private long baselineEmptyResults;
        private long nativeEmptyResults;
        private long baselineNanos;
        private long nativeNanos;
        private long nativeAttempts;
        private long nativeEffective;
        private String skipReason;
        private final Map<String, Long> nativeSkipReasons = new LinkedHashMap<String, Long>();

        public void rule(int value) {
            this.rule = value;
        }

        public void query(String role, int rowCount) {
            this.query(role, rowCount, 0L);
        }

        public void query(String role, int rowCount, long elapsedNanos) {
            this.query(role.startsWith("NATIVE"), rowCount, elapsedNanos);
        }

        public void query(boolean nativeCheck, int rowCount, long elapsedNanos) {
            if (nativeCheck) {
                ++this.nativeQueries;
                this.nativeRows += (long)rowCount;
                this.nativeNanos += elapsedNanos;
                if (rowCount == 0) {
                    ++this.nativeEmptyResults;
                }
            } else {
                ++this.baselineQueries;
                this.baselineRows += (long)rowCount;
                this.baselineNanos += elapsedNanos;
                if (rowCount == 0) {
                    ++this.baselineEmptyResults;
                }
            }
        }

        public void nativeAttempt() {
            ++this.nativeAttempts;
        }

        public void nativeEffective() {
            ++this.nativeEffective;
        }

        public void nativeSkipped(String reason) {
            String normalized = Attempt.normalizeReason(reason);
            this.nativeSkipReasons.merge(normalized, 1L, Long::sum);
        }

        public void skipped(String reason) {
            this.skipReason = Attempt.normalizeReason(reason);
        }

        private static String normalizeReason(String reason) {
            return reason == null || reason.trim().isEmpty() ? "UNSPECIFIED" : reason.trim();
        }
    }

    public static enum Outcome {
        COMPLETED,
        SKIPPED,
        FAILED;

    }
}

