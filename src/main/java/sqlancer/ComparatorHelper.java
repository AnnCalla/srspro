/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.SQLGlobalState;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;

public final class ComparatorHelper {
    public static final String SRS_ALERT_KEYWORD = "SRSPro ALERT";
    private static final Pattern SRS_RULE_PATTERN = Pattern.compile("(?:/\\*\\s*SRS(?:Pro)?\\s+rule=|\\[rule\\s+)(\\d+)", 2);

    private ComparatorHelper() {
    }

    public static boolean isEqualDouble(String first, String second) {
        try {
            double val = Double.parseDouble(first);
            double secVal = Double.parseDouble(second);
            return ComparatorHelper.equals(val, secVal);
        }
        catch (Exception e) {
            return false;
        }
    }

    static boolean equals(double a, double b) {
        if (a == b) {
            return true;
        }
        return Math.abs(a - b) < 0.001 * Math.max(Math.abs(a), Math.abs(b)) + 0.001;
    }

    public static void assumeTwoResultSetsAreEqual(List<List<String>> leftResultSet, List<List<String>> rightResultSet, String leftQueryString, String rightQueryString, SQLGlobalState<?, ?> state) {
        boolean validateResultSizeOnly;
        if (leftResultSet.size() != rightResultSet.size() && leftResultSet.size() != 0 && Math.abs(leftResultSet.size() - rightResultSet.size()) > 1) {
            String queryFormatString = "-- %s;" + System.lineSeparator() + "-- cardinality: %d" + System.lineSeparator();
            String firstQueryString = String.format(queryFormatString, leftQueryString, leftResultSet.size());
            String secondQueryString = String.format(queryFormatString, rightQueryString, rightResultSet.size());
            if (state != null) {
                state.getState().getLocalState().log(String.format("%s" + System.lineSeparator() + "%s", firstQueryString, secondQueryString));
            }
            String assertionMessage = String.format(ComparatorHelper.srsAlert(String.format("The size of the result sets mismatch (%d and %d)!", leftResultSet.size(), rightResultSet.size()), leftQueryString, rightQueryString) + System.lineSeparator() + "First query: \"%s\", whose cardinality is: %d" + System.lineSeparator() + "Second query: \"%s\", whose cardinality is: %d", leftQueryString, leftResultSet.size(), rightQueryString, rightResultSet.size());
            throw new AssertionError((Object)assertionMessage);
        }
        HashSet<List<String>> firstHashSet = new HashSet<List<String>>(leftResultSet);
        HashSet<List<String>> secondHashSet = new HashSet<List<String>>(rightResultSet);
        boolean bl = validateResultSizeOnly = state != null && state.getOptions().validateResultSizeOnly();
        if (!validateResultSizeOnly && !firstHashSet.equals(secondHashSet)) {
            HashSet<List<String>> firstResultSetMisses = new HashSet<List<String>>(firstHashSet);
            firstResultSetMisses.removeAll(secondHashSet);
            HashSet<List<String>> secondResultSetMisses = new HashSet<List<String>>(secondHashSet);
            secondResultSetMisses.removeAll(firstHashSet);
            if (firstResultSetMisses.isEmpty() || secondResultSetMisses.isEmpty()) {
                return;
            }
            boolean allNullRows = true;
            for (List<String> list : firstResultSetMisses) {
                boolean rowAllNull = true;
                for (String col : list) {
                    if (col == null) continue;
                    rowAllNull = false;
                    break;
                }
                if (rowAllNull) continue;
                allNullRows = false;
                break;
            }
            if (allNullRows) {
                return;
            }
            String queryFormatString = "-- \"%s\"; It misses: \"%s\"";
            String firstQueryString = String.format(queryFormatString, leftQueryString, firstResultSetMisses);
            String string = String.format(queryFormatString, rightQueryString, secondResultSetMisses);
            if (state != null) {
                state.getState().getLocalState().log(String.format("%s" + System.lineSeparator() + "%s", firstQueryString, string));
            }
            String assertionMessage = String.format(ComparatorHelper.srsAlert("The content of the result sets mismatch!", leftQueryString, rightQueryString) + System.lineSeparator() + "First query: \"%s\"" + System.lineSeparator() + "Second query: \"%s\"", leftQueryString, rightQueryString);
            throw new AssertionError((Object)assertionMessage);
        }
    }

    public static void assumeTwoResultSetsAreExactlyEqual(List<List<String>> leftResultSet, List<List<String>> rightResultSet, String leftQueryString, String rightQueryString, SQLGlobalState<?, ?> state) {
        Map<List<String>, Long> rightCounts;
        Map<List<String>, Long> leftCounts = ComparatorHelper.countRows(leftResultSet);
        if (!leftCounts.equals(rightCounts = ComparatorHelper.countRows(rightResultSet))) {
            ComparatorHelper.failStrictRelation("BAG_EQUAL", ComparatorHelper.firstBagDifference(leftCounts, rightCounts), state, "Q_LEFT: " + leftQueryString, "Q_RIGHT: " + rightQueryString);
        }
    }

    public static boolean resultBagsAreExactlyEqual(List<List<String>> leftResultSet, List<List<String>> rightResultSet) {
        return ComparatorHelper.countRows(leftResultSet).equals(ComparatorHelper.countRows(rightResultSet));
    }

    public static boolean resultSetsAsSetsAreExactlyEqual(List<List<String>> leftResultSet, List<List<String>> rightResultSet) {
        return ComparatorHelper.copyRowsAsSet(leftResultSet).equals(ComparatorHelper.copyRowsAsSet(rightResultSet));
    }

    public static void assumeQueriesAreExactlyEqual(String firstQuery, String secondQuery, ExpectedErrors errors, SQLGlobalState<?, ?> state) throws SQLException {
        List<List<String>> first = ComparatorHelper.getResultSetAllColumnAsStringExact(firstQuery, errors, state);
        List<List<String>> second = ComparatorHelper.getResultSetAllColumnAsStringExact(secondQuery, errors, state);
        ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(first, second, firstQuery, secondQuery, state);
    }

    public static void assumeProjectedResultSetsAreEqual(List<List<String>> projected, List<List<String>> wide, List<Integer> ordinals, String projectedQuery, String wideQuery, SQLGlobalState<?, ?> state) {
        ArrayList<List<String>> expected = new ArrayList<List<String>>();
        for (List<String> row : wide) {
            expected.add(ordinals.stream().map(row::get).collect(Collectors.toList()));
        }
        ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(projected, expected, projectedQuery, wideQuery, state);
    }

    public static void assumeResultSequencesAreExactlyEqual(List<List<String>> leftResultSet, List<List<String>> rightResultSet, String leftQueryString, String rightQueryString, SQLGlobalState<?, ?> state) {
        if (!leftResultSet.equals(rightResultSet)) {
            int commonLength;
            int mismatchIndex = commonLength = Math.min(leftResultSet.size(), rightResultSet.size());
            for (int i = 0; i < commonLength; ++i) {
                if (leftResultSet.get(i).equals(rightResultSet.get(i))) continue;
                mismatchIndex = i;
                break;
            }
            String leftRow = mismatchIndex < leftResultSet.size() ? leftResultSet.get(mismatchIndex).toString() : "<end>";
            String rightRow = mismatchIndex < rightResultSet.size() ? rightResultSet.get(mismatchIndex).toString() : "<end>";
            ComparatorHelper.failStrictRelation("SEQUENCE_EQUAL", String.format("index=%d, left=%s, right=%s", mismatchIndex, leftRow, rightRow), state, "Q_LEFT: " + leftQueryString, "Q_RIGHT: " + rightQueryString);
        }
    }

    public static void assumeResultSizesAreExactlyEqual(List<List<String>> leftResultSet, List<List<String>> rightResultSet, String leftQueryString, String rightQueryString, SQLGlobalState<?, ?> state) {
        if (leftResultSet.size() != rightResultSet.size()) {
            ComparatorHelper.failStrictRelation("CARDINALITY_EQUAL", String.format("left cardinality=%d, right cardinality=%d", leftResultSet.size(), rightResultSet.size()), state, "Q_LEFT: " + leftQueryString, "Q_RIGHT: " + rightQueryString);
        }
    }

    public static void assumeSetUnionRelation(List<List<String>> resultOr, List<List<String>> resultP, List<List<String>> resultQ, String queryOr, String queryP, String queryQ, SQLGlobalState<?, ?> state) {
        Set<List<String>> expected = ComparatorHelper.copyRowsAsSet(resultP);
        expected.addAll(ComparatorHelper.copyRowsAsSet(resultQ));
        Set<List<String>> actual = ComparatorHelper.copyRowsAsSet(resultOr);
        if (!actual.equals(expected)) {
            ComparatorHelper.failStrictRelation("SET_UNION", ComparatorHelper.setDifferenceDetails(actual, expected), state, "Q_OR: " + queryOr, "Q_P: " + queryP, "Q_Q: " + queryQ);
        }
    }

    public static void assumeSetIntersectionRelation(List<List<String>> resultAnd, List<List<String>> resultP, List<List<String>> resultQ, String queryAnd, String queryP, String queryQ, SQLGlobalState<?, ?> state) {
        Set<List<String>> expected = ComparatorHelper.copyRowsAsSet(resultP);
        expected.retainAll(ComparatorHelper.copyRowsAsSet(resultQ));
        Set<List<String>> actual = ComparatorHelper.copyRowsAsSet(resultAnd);
        if (!actual.equals(expected)) {
            ComparatorHelper.failStrictRelation("SET_INTERSECTION", ComparatorHelper.setDifferenceDetails(actual, expected), state, "Q_AND: " + queryAnd, "Q_P: " + queryP, "Q_Q: " + queryQ);
        }
    }

    public static void assumeBagIntersectionRelation(List<List<String>> resultAnd, List<List<String>> resultP, List<List<String>> resultQ, String queryAnd, String queryP, String queryQ, SQLGlobalState<?, ?> state) {
        Map<List<String>, Long> actual = ComparatorHelper.countRows(resultAnd);
        Map<List<String>, Long> p = ComparatorHelper.countRows(resultP);
        Map<List<String>, Long> q = ComparatorHelper.countRows(resultQ);
        HashMap<List<String>, Long> expected = new HashMap<List<String>, Long>();
        HashSet<List<String>> rows = new HashSet<List<String>>(p.keySet());
        rows.retainAll(q.keySet());
        for (List list : rows) {
            expected.put(list, Math.min(p.get(list), q.get(list)));
        }
        if (!actual.equals(expected)) {
            ComparatorHelper.failStrictRelation("BAG_INTERSECTION", ComparatorHelper.firstBagDifference(actual, expected), state, "Q_AND: " + queryAnd, "Q_P: " + queryP, "Q_Q: " + queryQ);
        }
    }

    public static void assumeResultSetHasNoDuplicates(List<List<String>> result, String query, SQLGlobalState<?, ?> state) {
        Map<List<String>, Long> counts = ComparatorHelper.countRows(result);
        for (Map.Entry<List<String>, Long> entry : counts.entrySet()) {
            if (entry.getValue() <= 1L) continue;
            ComparatorHelper.failStrictRelation("DISTINCT_UNIQUENESS", "row=" + String.valueOf(entry.getKey()) + ", multiplicity=" + String.valueOf(entry.getValue()), state, "QUERY: " + query);
        }
    }

    public static void assumeBagInclusionExclusion(List<List<String>> resultOr, List<List<String>> resultAnd, List<List<String>> resultP, List<List<String>> resultQ, String queryOr, String queryAnd, String queryP, String queryQ, SQLGlobalState<?, ?> state) {
        Map<List<String>, Long> orCounts = ComparatorHelper.countRows(resultOr);
        Map<List<String>, Long> andCounts = ComparatorHelper.countRows(resultAnd);
        Map<List<String>, Long> pCounts = ComparatorHelper.countRows(resultP);
        Map<List<String>, Long> qCounts = ComparatorHelper.countRows(resultQ);
        HashSet<List<String>> allRows = new HashSet<List<String>>();
        allRows.addAll(orCounts.keySet());
        allRows.addAll(andCounts.keySet());
        allRows.addAll(pCounts.keySet());
        allRows.addAll(qCounts.keySet());
        for (List list : allRows) {
            long right;
            long left = orCounts.getOrDefault(list, 0L) + andCounts.getOrDefault(list, 0L);
            if (left == (right = pCounts.getOrDefault(list, 0L) + qCounts.getOrDefault(list, 0L))) continue;
            String details = String.format("row=%s, mu_OR=%d, mu_AND=%d, mu_P=%d, mu_Q=%d, left=%d, right=%d", list, orCounts.getOrDefault(list, 0L), andCounts.getOrDefault(list, 0L), pCounts.getOrDefault(list, 0L), qCounts.getOrDefault(list, 0L), left, right);
            ComparatorHelper.failStrictRelation("BAG_INCLUSION_EXCLUSION", details, state, "Q_OR: " + queryOr, "Q_AND: " + queryAnd, "Q_P: " + queryP, "Q_Q: " + queryQ);
        }
    }

    public static void assumeGroupCountInclusionExclusion(List<List<String>> resultOr, List<List<String>> resultAnd, List<List<String>> resultP, List<List<String>> resultQ, String queryOr, String queryAnd, String queryP, String queryQ, SQLGlobalState<?, ?> state) {
        ComparatorHelper.assumeGroupCountInclusionExclusion(resultOr, resultAnd, resultP, resultQ, queryOr, queryAnd, queryP, queryQ, state, false);
    }

    public static void assumeGroupCountInclusionExclusion(List<List<String>> resultOr, List<List<String>> resultAnd, List<List<String>> resultP, List<List<String>> resultQ, String queryOr, String queryAnd, String queryP, String queryQ, SQLGlobalState<?, ?> state, boolean sameGroups) {
        Map<List<String>, BigInteger> orCounts = ComparatorHelper.parseGroupCounts(resultOr, "Q_OR");
        Map<List<String>, BigInteger> andCounts = ComparatorHelper.parseGroupCounts(resultAnd, "Q_AND");
        Map<List<String>, BigInteger> pCounts = ComparatorHelper.parseGroupCounts(resultP, "Q_P");
        Map<List<String>, BigInteger> qCounts = ComparatorHelper.parseGroupCounts(resultQ, "Q_Q");
        if (!(!sameGroups || orCounts.keySet().equals(andCounts.keySet()) && orCounts.keySet().equals(pCounts.keySet()) && orCounts.keySet().equals(qCounts.keySet()))) {
            ComparatorHelper.failStrictRelation("GROUP_DOMAIN_EQUAL", "conditional COUNT returned different groups", state, "Q_OR: " + queryOr, "Q_AND: " + queryAnd, "Q_P: " + queryP, "Q_Q: " + queryQ);
        }
        HashSet<List<String>> allGroups = new HashSet<List<String>>();
        allGroups.addAll(orCounts.keySet());
        allGroups.addAll(andCounts.keySet());
        allGroups.addAll(pCounts.keySet());
        allGroups.addAll(qCounts.keySet());
        for (List list : allGroups) {
            BigInteger right;
            BigInteger left = orCounts.getOrDefault(list, BigInteger.ZERO).add(andCounts.getOrDefault(list, BigInteger.ZERO));
            if (left.equals(right = pCounts.getOrDefault(list, BigInteger.ZERO).add(qCounts.getOrDefault(list, BigInteger.ZERO)))) continue;
            String details = String.format("group=%s, count_OR=%s, count_AND=%s, count_P=%s, count_Q=%s, left=%s, right=%s", list, orCounts.getOrDefault(list, BigInteger.ZERO), andCounts.getOrDefault(list, BigInteger.ZERO), pCounts.getOrDefault(list, BigInteger.ZERO), qCounts.getOrDefault(list, BigInteger.ZERO), left, right);
            ComparatorHelper.failStrictRelation("GROUP_COUNT_INCLUSION_EXCLUSION", details, state, "Q_OR: " + queryOr, "Q_AND: " + queryAnd, "Q_P: " + queryP, "Q_Q: " + queryQ);
        }
    }

    private static Map<List<String>, Long> countRows(List<List<String>> resultSet) {
        if (resultSet == null) {
            throw new AssertionError((Object)"result set must not be null");
        }
        HashMap<List<String>, Long> counts = new HashMap<List<String>, Long>();
        for (List<String> row : resultSet) {
            ArrayList<String> rowCopy = new ArrayList<String>(row);
            counts.put(rowCopy, counts.getOrDefault(rowCopy, 0L) + 1L);
        }
        return counts;
    }

    private static Set<List<String>> copyRowsAsSet(List<List<String>> resultSet) {
        if (resultSet == null) {
            throw new AssertionError((Object)"result set must not be null");
        }
        HashSet<List<String>> rows = new HashSet<List<String>>();
        for (List<String> row : resultSet) {
            rows.add(new ArrayList<String>(row));
        }
        return rows;
    }

    private static String firstBagDifference(Map<List<String>, Long> leftCounts, Map<List<String>, Long> rightCounts) {
        HashSet<List<String>> allRows = new HashSet<List<String>>();
        allRows.addAll(leftCounts.keySet());
        allRows.addAll(rightCounts.keySet());
        for (List list : allRows) {
            long right;
            long left = leftCounts.getOrDefault(list, 0L);
            if (left == (right = rightCounts.getOrDefault(list, 0L).longValue())) continue;
            return String.format("row=%s, left multiplicity=%d, right multiplicity=%d", list, left, right);
        }
        throw new AssertionError((Object)"no bag difference found");
    }

    private static String setDifferenceDetails(Set<List<String>> actual, Set<List<String>> expected) {
        HashSet<List<String>> unexpected = new HashSet<List<String>>(actual);
        unexpected.removeAll(expected);
        HashSet<List<String>> missing = new HashSet<List<String>>(expected);
        missing.removeAll(actual);
        return String.format("unexpected rows=%s, missing rows=%s", unexpected, missing);
    }

    private static Map<List<String>, BigInteger> parseGroupCounts(List<List<String>> resultSet, String role) {
        if (resultSet == null) {
            throw new AssertionError((Object)(role + " result set must not be null"));
        }
        HashMap<List<String>, BigInteger> counts = new HashMap<List<String>, BigInteger>();
        for (List<String> row : resultSet) {
            BigInteger count;
            if (row == null || row.isEmpty() || row.get(row.size() - 1) == null) {
                throw new AssertionError((Object)(role + " has an invalid GROUP COUNT row: " + String.valueOf(row)));
            }
            ArrayList<String> group = new ArrayList<String>(row.subList(0, row.size() - 1));
            try {
                String countValue = row.get(row.size() - 1);
                if (countValue.startsWith("N:")) {
                    countValue = countValue.substring(2);
                }
                count = new BigInteger(countValue);
            }
            catch (NumberFormatException e) {
                throw new AssertionError(role + " has a non-integer COUNT value: " + String.valueOf(row), e);
            }
            if (counts.putIfAbsent(group, count) != null) {
                throw new AssertionError((Object)(role + " returned duplicate group: " + String.valueOf(group)));
            }
        }
        return counts;
    }

    public static void failStrictRelation(String relation, String details, SQLGlobalState<?, ?> state, String ... queries) {
        String queryDetails = String.join((CharSequence)System.lineSeparator(), queries);
        String message = String.format("%s%s%s%s%s", ComparatorHelper.srsAlert("SRSPro strict relation failed: " + relation, queries), System.lineSeparator(), details, System.lineSeparator(), queryDetails);
        if (state != null) {
            state.getState().getLocalState().log("-- " + message.replace(System.lineSeparator(), System.lineSeparator() + "-- "));
        }
        throw new AssertionError((Object)message);
    }

    private static String srsAlert(String reason, String ... contexts) {
        String rule = "unknown";
        for (String context : contexts) {
            Matcher matcher;
            if (context == null || !(matcher = SRS_RULE_PATTERN.matcher(context)).find()) continue;
            rule = matcher.group(1);
            break;
        }
        return String.format("%s [rule %s]: %s", SRS_ALERT_KEYWORD, rule, reason);
    }

    public static void assumeResultIsZero(List<List<String>> leftResultSet, String leftQueryString, SQLGlobalState<?, ?> state) {
        List<String> firstRow = leftResultSet.get(0);
        int value = Integer.parseInt(firstRow.get(0));
        if (value == 0) {
            return;
        }
        String assertionMessage = String.format(ComparatorHelper.srsAlert("The empty query mismatch", leftQueryString) + ": \"%s\", whose result is: \"%d\".", leftQueryString, value);
        throw new AssertionError((Object)assertionMessage);
    }

    public static void assumeResultSetIsEmpty(List<List<String>> leftResultSet, String leftQueryString, SQLGlobalState<?, ?> state) {
        if (leftResultSet.size() == 0) {
            return;
        }
        String assertionMessage = String.format(ComparatorHelper.srsAlert("The empty query mismatch", leftQueryString) + ": \"%s\", whose size is: %d", leftQueryString, leftResultSet.size());
        throw new AssertionError((Object)assertionMessage);
    }

    public static void assumeTwoResultSizeAreEqual(List<List<String>> leftResultSet, List<List<String>> rightResultSet, String leftQueryString, String rightQueryString, SQLGlobalState<?, ?> state) {
        if (leftResultSet.size() != rightResultSet.size() && leftResultSet.size() != 0 && Math.abs(leftResultSet.size() - rightResultSet.size()) > 1) {
            String queryFormatString = "-- %s;" + System.lineSeparator() + "-- cardinality: %d" + System.lineSeparator();
            String firstQueryString = String.format(queryFormatString, leftQueryString, leftResultSet.size());
            String secondQueryString = String.format(queryFormatString, rightQueryString, rightResultSet.size());
            state.getState().getLocalState().log(String.format("%s" + System.lineSeparator() + "%s", firstQueryString, secondQueryString));
            String assertionMessage = String.format(ComparatorHelper.srsAlert(String.format("The size of the result sets mismatch (%d and %d)!", leftResultSet.size(), rightResultSet.size()), leftQueryString, rightQueryString) + System.lineSeparator() + "First query: \"%s\", whose cardinality is: %d" + System.lineSeparator() + "Second query: \"%s\", whose cardinality is: %d", leftQueryString, leftResultSet.size(), rightQueryString, rightResultSet.size());
            throw new AssertionError((Object)assertionMessage);
        }
    }

    public static List<String> getResultSetFirstColumnAsString(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state) throws SQLException {
        if (state.getOptions().logEachSelect()) {
            state.getLogger().writeCurrent(queryString);
            try {
                state.getLogger().getCurrentFileWriter().flush();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }
        boolean canonicalizeString = state.getOptions().canonicalizeSqlString();
        SQLQueryAdapter q = new SQLQueryAdapter(queryString, errors, true, canonicalizeString);
        ArrayList<String> resultSet = new ArrayList<String>();
        SQLancerResultSet result = null;
        try {
            result = q.executeAndGet(state, new String[0]);
            if (result == null) {
                throw new IgnoreMeException();
            }
            while (result.next()) {
                String resultTemp = result.getString(1);
                if (resultTemp != null) {
                    resultTemp = resultTemp.replaceAll("[\\.]0+$", "");
                }
                resultSet.add(resultTemp);
            }
        }
        catch (Exception e) {
            if (e instanceof IgnoreMeException) {
                throw e;
            }
            if (e.getMessage() == null) {
                throw new AssertionError(queryString, e);
            }
            if (errors.errorIsExpected(e.getMessage())) {
                throw new IgnoreMeException();
            }
            throw new AssertionError(queryString, e);
        }
        finally {
            if (result != null && !result.isClosed()) {
                result.close();
            }
        }
        return resultSet;
    }

    public static List<List<String>> getResultSetAllColumnAsString(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, true, false);
    }

    public static List<List<String>> getResultSetAllColumnAsStringExact(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, false, false);
    }

    public static List<List<String>> getResultSetAllColumnAsStringExact(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state, boolean canonicalizeSqlValues) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, false, canonicalizeSqlValues, null);
    }

    public static List<List<String>> getResultSetAllColumnAsStringExact(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state, boolean canonicalizeSqlValues, ResultSetMetadataConsumer metadataConsumer) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, false, canonicalizeSqlValues, metadataConsumer);
    }

    private static List<List<String>> getResultSetAllColumnAsString(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state, boolean normalizeTrailingDecimalZero, boolean canonicalizeSqlValues) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, normalizeTrailingDecimalZero, canonicalizeSqlValues, null);
    }

    /**
     * Like the exact variant, but asks the server for at most maxRows + 1 rows and skips the check
     * (IgnoreMeException "RESULT_TOO_LARGE") when the result exceeds maxRows, so client memory stays bounded.
     */
    public static List<List<String>> getResultSetAllColumnAsStringExact(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state, boolean canonicalizeSqlValues, int maxRows) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, false, canonicalizeSqlValues, null, maxRows);
    }

    public static List<List<String>> getResultSetAllColumnAsStringExact(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state, boolean canonicalizeSqlValues, ResultSetMetadataConsumer metadataConsumer, int maxRows) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, false, canonicalizeSqlValues, metadataConsumer, maxRows);
    }

    private static List<List<String>> getResultSetAllColumnAsString(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state, boolean normalizeTrailingDecimalZero, boolean canonicalizeSqlValues, ResultSetMetadataConsumer metadataConsumer) throws SQLException {
        return ComparatorHelper.getResultSetAllColumnAsString(queryString, errors, state, normalizeTrailingDecimalZero, canonicalizeSqlValues, metadataConsumer, 0);
    }

    private static List<List<String>> getResultSetAllColumnAsString(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state, boolean normalizeTrailingDecimalZero, boolean canonicalizeSqlValues, ResultSetMetadataConsumer metadataConsumer, int maxRows) throws SQLException {
        if (state.getOptions().logEachSelect()) {
            state.getLogger().writeCurrent(queryString);
            try {
                state.getLogger().getCurrentFileWriter().flush();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }
        boolean canonicalizeString = state.getOptions().canonicalizeSqlString();
        SQLQueryAdapter q = new SQLQueryAdapter(queryString, errors, true, canonicalizeString).withMaxRows(maxRows > 0 ? maxRows + 1 : 0);
        SQLancerResultSet result = null;
        ArrayList<List<String>> results = new ArrayList<List<String>>();
        try {
            result = q.executeAndGet(state, new String[0]);
            if (result == null) {
                throw new IgnoreMeException();
            }
            ResultSetMetaData metaData = result.get().getMetaData();
            if (metadataConsumer != null) {
                metadataConsumer.accept(metaData);
            }
            int fiednums = metaData.getColumnCount();
            while (result.next()) {
                ArrayList<String> row = new ArrayList<String>();
                for (int i = 1; i <= fiednums; ++i) {
                    String resultTemp;
                    if (canonicalizeSqlValues) {
                        resultTemp = ComparatorHelper.canonicalizeResultColumn(result.get(), i);
                    } else {
                        resultTemp = result.getString(i);
                        if (normalizeTrailingDecimalZero && resultTemp != null) {
                            resultTemp = resultTemp.replaceAll("[\\.]0+$", "");
                        }
                    }
                    row.add(resultTemp);
                }
                results.add(row);
                if (maxRows > 0 && results.size() > maxRows) {
                    throw new IgnoreMeException("RESULT_TOO_LARGE");
                }
            }
        }
        catch (Exception e) {
            if (e instanceof IgnoreMeException) {
                throw e;
            }
            if (e.getMessage() == null) {
                throw new AssertionError(queryString, e);
            }
            if (errors.errorIsExpected(e.getMessage())) {
                throw new IgnoreMeException();
            }
            throw new AssertionError(queryString, e);
        }
        finally {
            if (result != null && !result.isClosed()) {
                result.close();
            }
        }
        return results;
    }

    static String canonicalizeResultColumn(ResultSet resultSet, int columnIndex) throws SQLException {
        ResultSetMetaData metadata = resultSet.getMetaData();
        if ("numeric".equalsIgnoreCase(metadata.getColumnTypeName(columnIndex))) {
            // PostgreSQL numeric also supports infinities that getObject() cannot convert to BigDecimal.
            String number = resultSet.getString(columnIndex);
            if (number == null) {
                return null;
            }
            String canonicalNumber = ComparatorHelper.canonicalizeNumber(number);
            return "N:" + (canonicalNumber == null ? number : canonicalNumber);
        }
        if ("money".equalsIgnoreCase(metadata.getColumnTypeName(columnIndex))) {
            String money = resultSet.getString(columnIndex);
            return money == null ? null : "M:" + money;
        }
        Object value = resultSet.getObject(columnIndex);
        String displayedValue = resultSet.getString(columnIndex);
        if (value instanceof byte[] && (metadata.getColumnType(columnIndex) == -7 || metadata.getColumnType(columnIndex) == 16 || "BOOL".equalsIgnoreCase(metadata.getColumnTypeName(columnIndex)) || "BOOLEAN".equalsIgnoreCase(metadata.getColumnTypeName(columnIndex)))) {
            byte[] bytes = (byte[])value;
            if (bytes.length == 1 && (bytes[0] == 0 || bytes[0] == 48)) {
                return "N:0";
            }
            if (bytes.length == 1 && (bytes[0] == 1 || bytes[0] == 49)) {
                return "N:1";
            }
        }
        return ComparatorHelper.canonicalizeSqlValue(value, displayedValue);
    }

    static String canonicalizeSqlValue(Object value, String displayedValue) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean) {
            String displayedNumber = ComparatorHelper.canonicalizeNumber(displayedValue);
            if (displayedNumber != null) {
                return "N:" + displayedNumber;
            }
            return (Boolean)value != false ? "N:1" : "N:0";
        }
        if (value instanceof Number) {
            String number = value.toString();
            String canonicalNumber = ComparatorHelper.canonicalizeNumber(number);
            if (canonicalNumber != null) {
                number = canonicalNumber;
            }
            return "N:" + number;
        }
        if (value instanceof byte[]) {
            StringBuilder hex = new StringBuilder("B:");
            for (byte b : (byte[])value) {
                hex.append(String.format("%02x", b & 0xFF));
            }
            return hex.toString();
        }
        if (value instanceof CharSequence || value instanceof Character) {
            return "S:" + displayedValue;
        }
        if (value instanceof Date) {
            return "T:" + displayedValue;
        }
        return value.getClass().getName() + ":" + displayedValue;
    }

    private static String canonicalizeNumber(String number) {
        if (number == null) {
            return null;
        }
        try {
            BigDecimal decimal = new BigDecimal(number);
            if (decimal.signum() == 0 && number.trim().startsWith("-")) {
                return "-0";
            }
            return decimal.stripTrailingZeros().toPlainString();
        }
        catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static void assumeResultSetsAreEqual(List<String> resultSet, List<String> secondResultSet, String originalQueryString, List<String> combinedString, SQLGlobalState<?, ?> state) {
        if (resultSet.size() != secondResultSet.size()) {
            String queryFormatString = "-- %s;" + System.lineSeparator() + "-- cardinality: %d" + System.lineSeparator();
            String firstQueryString = String.format(queryFormatString, originalQueryString, resultSet.size());
            String combinedQueryString = String.join((CharSequence)";", combinedString);
            String secondQueryString = String.format(queryFormatString, combinedQueryString, secondResultSet.size());
            state.getState().getLocalState().log(String.format("%s" + System.lineSeparator() + "%s", firstQueryString, secondQueryString));
            String assertionMessage = String.format(ComparatorHelper.srsAlert(String.format("The size of the result sets mismatch (%d and %d)!", resultSet.size(), secondResultSet.size()), originalQueryString, combinedQueryString) + System.lineSeparator() + "First query: \"%s\", whose cardinality is: %d" + System.lineSeparator() + "Second query: \"%s\", whose cardinality is: %d", originalQueryString, resultSet.size(), combinedQueryString, secondResultSet.size());
            throw new AssertionError((Object)assertionMessage);
        }
        HashSet<String> firstHashSet = new HashSet<String>(resultSet);
        HashSet<String> secondHashSet = new HashSet<String>(secondResultSet);
        boolean validateResultSizeOnly = state.getOptions().validateResultSizeOnly();
        if (!validateResultSizeOnly && !firstHashSet.equals(secondHashSet)) {
            HashSet<String> firstResultSetMisses = new HashSet<String>(firstHashSet);
            firstResultSetMisses.removeAll(secondHashSet);
            HashSet<String> secondResultSetMisses = new HashSet<String>(secondHashSet);
            secondResultSetMisses.removeAll(firstHashSet);
            String queryFormatString = "-- \"%s\"; It misses: \"%s\"";
            String firstQueryString = String.format(queryFormatString, originalQueryString, firstResultSetMisses);
            String secondQueryString = String.format(queryFormatString, String.join((CharSequence)";", combinedString), secondResultSetMisses);
            state.getState().getLocalState().log(String.format("%s" + System.lineSeparator() + "%s", firstQueryString, secondQueryString));
            String assertionMessage = String.format(ComparatorHelper.srsAlert("The content of the result sets mismatch!", originalQueryString, String.join((CharSequence)";", combinedString)) + System.lineSeparator() + "First query: \"%s\"" + System.lineSeparator() + "Second query: \"%s\"", originalQueryString, combinedString);
            throw new AssertionError((Object)assertionMessage);
        }
    }

    public static void assumeTwoResultSetsAreEqual(List<List<String>> resultSet, List<List<String>> secondResultSet, String originalQueryString, List<String> combinedString, SQLGlobalState<?, ?> state) {
        if (resultSet.size() != secondResultSet.size()) {
            String queryFormatString = "-- %s;" + System.lineSeparator() + "-- cardinality: %d" + System.lineSeparator();
            String firstQueryString = String.format(queryFormatString, originalQueryString, resultSet.size());
            String combinedQueryString = String.join((CharSequence)";", combinedString);
            String secondQueryString = String.format(queryFormatString, combinedQueryString, secondResultSet.size());
            state.getState().getLocalState().log(String.format("%s" + System.lineSeparator() + "%s", firstQueryString, secondQueryString));
            String assertionMessage = String.format(ComparatorHelper.srsAlert(String.format("The size of the result sets mismatch (%d and %d)!", resultSet.size(), secondResultSet.size()), originalQueryString, combinedQueryString) + System.lineSeparator() + "First query: \"%s\", whose cardinality is: %d" + System.lineSeparator() + "Second query: \"%s\", whose cardinality is: %d", originalQueryString, resultSet.size(), combinedQueryString, secondResultSet.size());
            throw new AssertionError((Object)assertionMessage);
        }
        HashSet<List<String>> firstHashSet = new HashSet<List<String>>(resultSet);
        HashSet<List<String>> secondHashSet = new HashSet<List<String>>(secondResultSet);
        boolean validateResultSizeOnly = state.getOptions().validateResultSizeOnly();
        if (!validateResultSizeOnly && !firstHashSet.equals(secondHashSet)) {
            HashSet<List<String>> firstResultSetMisses = new HashSet<List<String>>(firstHashSet);
            firstResultSetMisses.removeAll(secondHashSet);
            HashSet<List<String>> secondResultSetMisses = new HashSet<List<String>>(secondHashSet);
            secondResultSetMisses.removeAll(firstHashSet);
            String queryFormatString = "-- Query: \"%s\"; It misses: \"%s\"";
            String firstQueryString = String.format(queryFormatString, originalQueryString, firstResultSetMisses);
            String secondQueryString = String.format(queryFormatString, String.join((CharSequence)";", combinedString), secondResultSetMisses);
            state.getState().getLocalState().log(String.format("%s" + System.lineSeparator() + "%s", firstQueryString, secondQueryString));
            String assertionMessage = String.format(ComparatorHelper.srsAlert("The content of the result sets mismatch!", originalQueryString, secondQueryString) + System.lineSeparator() + "First query: \"%s\"" + System.lineSeparator() + "Second query: \"%s\"", originalQueryString, secondQueryString);
            throw new AssertionError((Object)assertionMessage);
        }
    }

    public static void assumeTwoResultSetsAreEqual(List<List<String>> resultSet, List<List<String>> leftResult, List<List<String>> rightResult, List<List<String>> secondResultSet, String leftQuery, String rightQuery, String originalQueryString, SQLGlobalState<?, ?> state) {
        if (resultSet.size() != secondResultSet.size()) {
            String assertionMessage = String.format(ComparatorHelper.srsAlert(String.format("The size of the result sets mismatch (%d and %d)!", resultSet.size(), secondResultSet.size()), leftQuery, rightQuery, originalQueryString) + System.lineSeparator() + "Left query: \"%s\", whose cardinality is: %d" + System.lineSeparator() + "Right query:\"%s\", whose cardinality is: %d" + System.lineSeparator() + "Merged, whose cardinality is: %d" + System.lineSeparator() + "Full query:\"%s\", whose cardinality is: %d", leftQuery, leftResult.size(), rightQuery, rightResult.size(), resultSet.size(), originalQueryString, secondResultSet.size());
            throw new AssertionError((Object)assertionMessage);
        }
        HashSet<List<String>> firstHashSet = new HashSet<List<String>>(resultSet);
        HashSet<List<String>> secondHashSet = new HashSet<List<String>>(secondResultSet);
        boolean validateResultSizeOnly = state.getOptions().validateResultSizeOnly();
        if (!validateResultSizeOnly && !firstHashSet.equals(secondHashSet)) {
            HashSet<List<String>> firstResultSetMisses = new HashSet<List<String>>(firstHashSet);
            firstResultSetMisses.removeAll(secondHashSet);
            HashSet<List<String>> secondResultSetMisses = new HashSet<List<String>>(secondHashSet);
            secondResultSetMisses.removeAll(firstHashSet);
            String assertionMessage = String.format(ComparatorHelper.srsAlert("The content of the result sets mismatch!", leftQuery, rightQuery, originalQueryString) + System.lineSeparator() + "Left query : \"%s\"" + System.lineSeparator() + "Right query: \"%s\"" + System.lineSeparator() + "Full query: \"%s\"", leftQuery, rightQuery, originalQueryString);
            throw new AssertionError((Object)assertionMessage);
        }
    }

    public static void assumeResultSetsAreEqual(List<String> resultSet, List<String> secondResultSet, String originalQueryString, List<String> combinedString, SQLGlobalState<?, ?> state, UnaryOperator<String> canonicalizationRule) {
        List<String> canonicalizedResultSet = resultSet.stream().map(canonicalizationRule).collect(Collectors.toList());
        List<String> canonicalizedSecondResultSet = secondResultSet.stream().map(canonicalizationRule).collect(Collectors.toList());
        ComparatorHelper.assumeResultSetsAreEqual(canonicalizedResultSet, canonicalizedSecondResultSet, originalQueryString, combinedString, state);
    }

    public static List<String> getCombinedResultSet(String firstQueryString, String secondQueryString, String thirdQueryString, List<String> combinedString, boolean asUnion, SQLGlobalState<?, ?> state, ExpectedErrors errors) throws SQLException {
        List<String> secondResultSet;
        if (asUnion) {
            String unionString = firstQueryString + " UNION ALL " + secondQueryString + " UNION ALL " + thirdQueryString;
            combinedString.add(unionString);
            secondResultSet = ComparatorHelper.getResultSetFirstColumnAsString(unionString, errors, state);
        } else {
            secondResultSet = new ArrayList<String>();
            secondResultSet.addAll(ComparatorHelper.getResultSetFirstColumnAsString(firstQueryString, errors, state));
            secondResultSet.addAll(ComparatorHelper.getResultSetFirstColumnAsString(secondQueryString, errors, state));
            secondResultSet.addAll(ComparatorHelper.getResultSetFirstColumnAsString(thirdQueryString, errors, state));
            combinedString.add(firstQueryString);
            combinedString.add(secondQueryString);
            combinedString.add(thirdQueryString);
        }
        return secondResultSet;
    }

    public static List<String> getCombinedResultSetNoDuplicates(String firstQueryString, String secondQueryString, String thirdQueryString, List<String> combinedString, boolean asUnion, SQLGlobalState<?, ?> state, ExpectedErrors errors) throws SQLException {
        String unionString = asUnion ? firstQueryString + " UNION " + secondQueryString + " UNION " + thirdQueryString : "SELECT DISTINCT * FROM (" + firstQueryString + " UNION ALL " + secondQueryString + " UNION ALL " + thirdQueryString + ")";
        combinedString.add(unionString);
        List<String> secondResultSet = ComparatorHelper.getResultSetFirstColumnAsString(unionString, errors, state);
        return secondResultSet;
    }

    public static String canonicalizeResultValue(String value) {
        if (value == null) {
            return value;
        }
        switch (value) {
            case "-0.0": {
                return "0.0";
            }
            case "-0": {
                return "0";
            }
        }
        return value;
    }

    @FunctionalInterface
    public static interface ResultSetMetadataConsumer {
        public void accept(ResultSetMetaData var1) throws SQLException;
    }
}

