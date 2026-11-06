/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

public final class MySQLBugs {
    public static boolean bug99127 = true;
    public static boolean bug99181 = true;
    public static boolean bug99183 = true;
    public static boolean bug95894 = true;
    public static boolean bug99135 = true;
    public static boolean bug111471 = true;
    public static boolean bug117945 = true;
    public static boolean bug107608 = true;
    /** COUNT(DISTINCT (SELECT ..)) returns 1 when the scalar subquery is NULL (SRS chain step AGGREGATE). */
    public static boolean countDistinctOfNullSubquery = true;
    /** A semijoin by duplicate weedout over a derived INTERSECT ALL or EXCEPT ALL removes its duplicate rows (SRS chain step JOIN). */
    public static boolean weedoutOverBagSetOperation = true;

    private MySQLBugs() {
    }
}

