/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import sqlancer.IgnoreMeException;
import sqlancer.MainOptions;

public final class Randomly {
    private static StringGenerationStrategy stringGenerationStrategy = StringGenerationStrategy.SOPHISTICATED;
    private static int maxStringLength = 10;
    private static boolean useCaching = true;
    private static int cacheSize = 100;
    private static boolean suppressSignedZeroBias;
    private final List<Long> cachedLongs = new ArrayList<Long>();
    private final List<Integer> cachedIntegers = new ArrayList<Integer>();
    private final List<String> cachedStrings = new ArrayList<String>();
    private final List<Double> cachedDoubles = new ArrayList<Double>();
    private final List<byte[]> cachedBytes = new ArrayList<byte[]>();
    private Supplier<String> provider;
    private static final ThreadLocal<Random> THREAD_RANDOM;
    private long seed;

    private void addToCache(long val) {
        if (useCaching && this.cachedLongs.size() < cacheSize && !this.cachedLongs.contains(val)) {
            this.cachedLongs.add(val);
        }
    }

    private void addToCache(int val) {
        if (useCaching && this.cachedIntegers.size() < cacheSize && !this.cachedIntegers.contains(val)) {
            this.cachedIntegers.add(val);
        }
    }

    private void addToCache(double val) {
        if (useCaching && this.cachedDoubles.size() < cacheSize && !this.cachedDoubles.contains(val)) {
            this.cachedDoubles.add(val);
        }
    }

    private void addToCache(String val) {
        if (useCaching && this.cachedStrings.size() < cacheSize && !this.cachedStrings.contains(val)) {
            this.cachedStrings.add(val);
        }
    }

    private Long getFromLongCache() {
        if (!useCaching || this.cachedLongs.isEmpty()) {
            return null;
        }
        return Randomly.fromList(this.cachedLongs);
    }

    private Integer getFromIntegerCache() {
        if (!useCaching || this.cachedIntegers.isEmpty()) {
            return null;
        }
        return Randomly.fromList(this.cachedIntegers);
    }

    private Double getFromDoubleCache() {
        if (!useCaching) {
            return null;
        }
        if (Randomly.getBoolean() && !this.cachedLongs.isEmpty()) {
            return (double)Randomly.fromList(this.cachedLongs);
        }
        if (!this.cachedDoubles.isEmpty()) {
            return Randomly.fromList(this.cachedDoubles);
        }
        return null;
    }

    private String getFromStringCache() {
        if (!useCaching) {
            return null;
        }
        if (Randomly.getBoolean() && !this.cachedLongs.isEmpty()) {
            return String.valueOf(Randomly.fromList(this.cachedLongs));
        }
        if (Randomly.getBoolean() && !this.cachedDoubles.isEmpty()) {
            return String.valueOf(Randomly.fromList(this.cachedDoubles));
        }
        if (Randomly.getBoolean() && !this.cachedBytes.isEmpty() && stringGenerationStrategy == StringGenerationStrategy.SOPHISTICATED) {
            return new String(Randomly.fromList(this.cachedBytes));
        }
        if (!this.cachedStrings.isEmpty()) {
            String randomString = Randomly.fromList(this.cachedStrings);
            if (Randomly.getBoolean()) {
                return randomString;
            }
            return stringGenerationStrategy.transformCachedString(this, randomString);
        }
        return null;
    }

    private static boolean cacheProbability() {
        return useCaching && Randomly.getNextLong(0L, 3L) == 1L;
    }

    public static <T> T fromList(List<T> list) {
        return list.get((int)Randomly.getNextLong(0L, list.size()));
    }

    @SafeVarargs
    public static <T> T fromOptions(T ... options) {
        return options[Randomly.getNextInt(0, options.length)];
    }

    @SafeVarargs
    public static <T> List<T> nonEmptySubset(T ... options) {
        int nr = 1 + Randomly.getNextInt(0, options.length);
        return Randomly.extractNrRandomColumns(Arrays.asList(options), nr);
    }

    public static <T> List<T> nonEmptySubset(List<T> columns) {
        int nr = 1 + Randomly.getNextInt(0, columns.size());
        return Randomly.nonEmptySubset(columns, nr);
    }

    public static <T> List<T> nonEmptyJoinSubset(List<T> columns) {
        return Randomly.nonEmptySubset(columns, 2);
    }

    public static <T> List<T> nonEmptySubset(List<T> columns, int nr) {
        if (nr > columns.size()) {
            throw new AssertionError((Object)(String.valueOf(columns) + " " + nr));
        }
        return Randomly.extractNrRandomColumns(columns, nr);
    }

    public static <T> List<T> nonEmptySubsetLeast(List<T> columns, int min) {
        int nr = Randomly.getNextInt(min, columns.size() + 1);
        assert (nr <= columns.size());
        return Randomly.extractNrRandomColumns(columns, nr);
    }

    public static <T> List<T> nonEmptySubsetPotentialDuplicates(List<T> columns) {
        ArrayList<T> arr = new ArrayList<T>();
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            arr.add(Randomly.fromList(columns));
        }
        return arr;
    }

    public static <T> List<T> subset(List<T> columns) {
        int nr = Randomly.getNextInt(0, columns.size() + 1);
        return Randomly.extractNrRandomColumns(columns, nr);
    }

    public static <T> List<T> subset(int nr, T ... values) {
        ArrayList list = new ArrayList();
        Collections.addAll(list, values);
        return Randomly.extractNrRandomColumns(list, nr);
    }

    public static <T> List<T> subset(T ... values) {
        ArrayList<T> list = new ArrayList<T>(Arrays.asList(values));
        return Randomly.subset(list);
    }

    public static <T> List<T> extractNrRandomColumns(List<T> columns, int nr) {
        assert (nr >= 0);
        ArrayList selectedColumns = new ArrayList();
        ArrayList<T> remainingColumns = new ArrayList<T>(columns);
        for (int i = 0; i < nr; ++i) {
            selectedColumns.add(remainingColumns.remove(Randomly.getNextInt(0, remainingColumns.size())));
        }
        return selectedColumns;
    }

    public static int smallNumber() {
        return (int)Math.abs(Randomly.getThreadRandom().get().nextGaussian()) * 2;
    }

    public static boolean getBoolean() {
        return Randomly.getThreadRandom().get().nextBoolean();
    }

    public static double getPercentage() {
        return Randomly.getThreadRandom().get().nextDouble();
    }

    private static ThreadLocal<Random> getThreadRandom() {
        if (THREAD_RANDOM.get() == null) {
            THREAD_RANDOM.set(new Random());
        }
        return THREAD_RANDOM;
    }

    public long getInteger() {
        Long l;
        if (Randomly.smallBiasProbability()) {
            return Randomly.fromOptions(-1L, Long.MAX_VALUE, Long.MIN_VALUE, 1L, 0L);
        }
        if (Randomly.cacheProbability() && (l = this.getFromLongCache()) != null) {
            return l;
        }
        long nextLong = Randomly.getThreadRandom().get().nextInt();
        this.addToCache(nextLong);
        return nextLong;
    }

    public int getintMintoMax(int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException(min + " " + max);
        }
        return (int)Randomly.getNextLong(min, (long)max + 1L);
    }

    public String getString() {
        return stringGenerationStrategy.getString(this);
    }

    public byte[] getBytes() {
        int size = Randomly.smallNumber();
        byte[] arr = new byte[size];
        Randomly.getThreadRandom().get().nextBytes(arr);
        return arr;
    }

    public long getNonZeroInteger() {
        long value;
        Long l;
        if (Randomly.smallBiasProbability()) {
            return Randomly.fromOptions(-1L, Long.MAX_VALUE, Long.MIN_VALUE, 1L);
        }
        if (Randomly.cacheProbability() && (l = this.getFromLongCache()) != null && l != 0L) {
            return l;
        }
        while ((value = this.getInteger()) == 0L) {
        }
        this.addToCache(value);
        return value;
    }

    public long getPositiveInteger() {
        Long value;
        if (Randomly.cacheProbability() && (value = this.getFromLongCache()) != null && value >= 0L) {
            return value;
        }
        long value2 = Randomly.smallBiasProbability() ? Randomly.fromOptions(0L, Long.MAX_VALUE, 1L) : Randomly.getNextLong(0L, Long.MAX_VALUE);
        this.addToCache(value2);
        assert (value2 >= 0L);
        return value2;
    }

    public int getPositiveIntegerInt() {
        Integer value;
        if (Randomly.cacheProbability() && (value = this.getFromIntegerCache()) != null && value >= 0) {
            return value;
        }
        int value2 = Randomly.smallBiasProbability() ? Randomly.fromOptions(0, Integer.MAX_VALUE, 1) : Randomly.getNextInt(0, Integer.MAX_VALUE);
        this.addToCache(value2);
        assert (value2 >= 0);
        return value2;
    }

    public double getFiniteDouble() {
        double val;
        while (!Double.isFinite(val = this.getDouble())) {
        }
        return val;
    }

    public double getDouble() {
        Double d;
        if (Randomly.smallBiasProbability()) {
            if (suppressSignedZeroBias) {
                return Randomly.fromOptions(0.0, Double.MAX_VALUE, -1.7976931348623157E308, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
            }
            return Randomly.fromOptions(0.0, -0.0, Double.MAX_VALUE, -1.7976931348623157E308, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
        }
        if (Randomly.cacheProbability() && (d = this.getFromDoubleCache()) != null) {
            return d;
        }
        double value = Randomly.getThreadRandom().get().nextDouble();
        this.addToCache(value);
        return value;
    }

    private static boolean smallBiasProbability() {
        return Randomly.getThreadRandom().get().nextInt(100) == 1;
    }

    public static boolean getBooleanWithRatherLowProbability() {
        return Randomly.getThreadRandom().get().nextInt(10) == 1;
    }

    public static boolean getBooleanWithSmallProbability() {
        return Randomly.smallBiasProbability();
    }

    public int getInteger(int left, int right) {
        if (left == right) {
            return left;
        }
        return (int)this.getLong(left, right);
    }

    public long getLong(long left, long right) {
        if (left == right) {
            return left;
        }
        return Randomly.getNextLong(left, right);
    }

    public BigInteger getBigInteger(BigInteger left, BigInteger right) {
        if (left.equals(right)) {
            return left;
        }
        BigInteger result = new BigInteger(String.valueOf(this.getInteger(left.intValue(), right.intValue())));
        if (result.compareTo(left) < 0 && result.compareTo(right) > 0) {
            throw new IgnoreMeException();
        }
        return result;
    }

    public BigDecimal getRandomBigDecimal() {
        return BigDecimal.valueOf(Randomly.getThreadRandom().get().nextDouble());
    }

    public long getPositiveIntegerNotNull() {
        long val;
        while ((val = this.getPositiveInteger()) == 0L) {
        }
        return val;
    }

    public static long getNonCachedInteger() {
        return Randomly.getThreadRandom().get().nextLong();
    }

    public static long getPositiveOrZeroNonCachedInteger() {
        return Randomly.getNextLong(0L, Long.MAX_VALUE);
    }

    public static long getNotCachedInteger(int lower, int upper) {
        return Randomly.getNextLong(lower, upper);
    }

    public Randomly(Supplier<String> provider) {
        this.provider = provider;
    }

    public Randomly() {
        THREAD_RANDOM.set(new Random());
    }

    public Randomly(long seed) {
        this.seed = seed;
        THREAD_RANDOM.set(new Random(seed));
    }

    public static double getUncachedDouble() {
        return Randomly.getThreadRandom().get().nextDouble();
    }

    public String getChar() {
        String s;
        while ((s = this.getString()).isEmpty()) {
        }
        return s.substring(0, 1);
    }

    public String getAlphabeticChar() {
        String s;
        while (!Character.isAlphabetic((s = this.getChar()).charAt(0))) {
        }
        return s;
    }

    private static long getNextLong(long lower, long upper) {
        if (lower > upper) {
            throw new IllegalArgumentException(lower + " " + upper);
        }
        if (lower == upper) {
            return lower;
        }
        return Randomly.getThreadRandom().get().longs(lower, upper).findFirst().getAsLong();
    }

    private static int getNextInt(int lower, int upper) {
        return (int)Randomly.getNextLong(lower, upper);
    }

    public long getSeed() {
        return this.seed;
    }

    public static void initialize(MainOptions options) {
        stringGenerationStrategy = options.getRandomStringGenerationStrategy();
        maxStringLength = options.getMaxStringConstantLength();
        useCaching = options.useConstantCaching();
        cacheSize = options.getConstantCacheSize();
    }

    public static void setSuppressSignedZeroBias(boolean suppress) {
        suppressSignedZeroBias = suppress;
    }

    static {
        THREAD_RANDOM = new ThreadLocal();
    }

    public static enum StringGenerationStrategy {
        NUMERIC{

            @Override
            public String getString(Randomly r) {
                return StringGenerationStrategy.getStringOfAlphabet(r, StringGenerationStrategy.NUMERIC_ALPHABET);
            }
        }
        ,
        ALPHANUMERIC{

            @Override
            public String getString(Randomly r) {
                return StringGenerationStrategy.getStringOfAlphabet(r, StringGenerationStrategy.ALPHANUMERIC_ALPHABET);
            }
        }
        ,
        ALPHANUMERIC_SPECIALCHAR{

            @Override
            public String getString(Randomly r) {
                return StringGenerationStrategy.getStringOfAlphabet(r, StringGenerationStrategy.ALPHANUMERIC_SPECIALCHAR_ALPHABET);
            }
        }
        ,
        SOPHISTICATED{
            private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#<>/.,~-+'*()[]{} ^*?%_\t\n\r|&\\";

            @Override
            public String getString(Randomly r) {
                String s;
                if (Randomly.smallBiasProbability()) {
                    if (suppressSignedZeroBias) {
                        return Randomly.fromOptions("TRUE", "FALSE", "0.0", "1e500", "-1e500");
                    }
                    return Randomly.fromOptions("TRUE", "FALSE", "0.0", "-0.0", "1e500", "-1e500");
                }
                if (Randomly.cacheProbability() && (s = r.getFromStringCache()) != null) {
                    return s;
                }
                int n = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#<>/.,~-+'*()[]{} ^*?%_\t\n\r|&\\".length();
                StringBuilder sb = new StringBuilder();
                int chars = StringGenerationStrategy.getStringLength(r);
                for (int i = 0; i < chars; ++i) {
                    if (Randomly.getBooleanWithRatherLowProbability()) {
                        char val = (char)r.getInteger();
                        if (val == '\u0000') continue;
                        sb.append(val);
                        continue;
                    }
                    sb.append("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#<>/.,~-+'*()[]{} ^*?%_\t\n\r|&\\".charAt(Randomly.getNextInt(0, n)));
                }
                while (Randomly.getBooleanWithSmallProbability()) {
                    String[][] pairs = new String[][]{{"{", "}"}, {"[", "]"}, {"(", ")"}};
                    int idx = (int)Randomly.getNotCachedInteger(0, pairs.length);
                    int left = (int)Randomly.getNotCachedInteger(0, sb.length() + 1);
                    sb.insert(left, pairs[idx][0]);
                    int right = (int)Randomly.getNotCachedInteger(left + 1, sb.length() + 1);
                    sb.insert(right, pairs[idx][1]);
                }
                if (r.provider != null) {
                    while (Randomly.getBooleanWithSmallProbability()) {
                        if (sb.length() == 0) {
                            sb.append(r.provider.get());
                            continue;
                        }
                        sb.insert((int)Randomly.getNotCachedInteger(0, sb.length()), r.provider.get());
                    }
                }
                String s2 = sb.toString();
                r.addToCache(s2);
                return s2;
            }

            @Override
            public String transformCachedString(Randomly r, String randomString) {
                if (Randomly.getBoolean()) {
                    return randomString.toLowerCase();
                }
                if (Randomly.getBoolean()) {
                    return randomString.toUpperCase();
                }
                char[] chars = randomString.toCharArray();
                if (chars.length != 0) {
                    for (int i = 0; i < Randomly.smallNumber(); ++i) {
                        chars[r.getInteger((int)0, (int)chars.length)] = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#<>/.,~-+'*()[]{} ^*?%_\t\n\r|&\\".charAt(r.getInteger(0, "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#<>/.,~-+'*()[]{} ^*?%_\t\n\r|&\\".length()));
                    }
                }
                return new String(chars);
            }
        };

        private static final String ALPHANUMERIC_SPECIALCHAR_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#<>/.,~-+'*()[]{} ^*?%_\t\n\r|&\\";
        private static final String ALPHANUMERIC_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        private static final String NUMERIC_ALPHABET = "0123456789";

        private static int getStringLength(Randomly r) {
            int chars = Randomly.getBoolean() ? Randomly.smallNumber() : r.getInteger(0, maxStringLength);
            return chars;
        }

        private static String getStringOfAlphabet(Randomly r, String alphabet) {
            int chars = StringGenerationStrategy.getStringLength(r);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < chars; ++i) {
                sb.append(alphabet.charAt(Randomly.getNextInt(0, alphabet.length())));
            }
            return sb.toString();
        }

        public abstract String getString(Randomly var1);

        public String transformCachedString(Randomly r, String s) {
            return s;
        }
    }
}

