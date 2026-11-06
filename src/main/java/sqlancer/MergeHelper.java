/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.util.ArrayList;
import java.util.List;

public final class MergeHelper {
    private MergeHelper() {
    }

    public static List<List<String>> mergeLeftRightJoin(List<List<String>> results1, List<List<String>> results2, boolean group) {
        int i;
        ArrayList<List<String>> mergedSet = new ArrayList<List<String>>();
        ArrayList<List<String>> tmpSet = new ArrayList<List<String>>();
        for (i = 0; i < results1.size(); ++i) {
            mergedSet.add(results1.get(i));
        }
        for (i = 0; i < results2.size(); ++i) {
            List<String> row = results2.get(i);
            if (!group) {
                if (!MergeHelper.isNull(row) && mergedSet.contains(row)) continue;
                tmpSet.add(row);
                continue;
            }
            if (mergedSet.contains(row)) continue;
            tmpSet.add(row);
        }
        mergedSet.addAll(tmpSet);
        return mergedSet;
    }

    public static List<List<String>> mergeTwoSet(List<List<String>> results1, List<List<String>> results2) {
        int i;
        ArrayList<List<String>> mergedSet = new ArrayList<List<String>>();
        for (i = 0; i < results1.size(); ++i) {
            mergedSet.add(results1.get(i));
        }
        for (i = 0; i < results2.size(); ++i) {
            List<String> row = results2.get(i);
            if (mergedSet.contains(row)) continue;
            mergedSet.add(row);
        }
        return mergedSet;
    }

    public static boolean isNull(List<String> row) {
        for (String element : row) {
            if (element == null) continue;
            return false;
        }
        return true;
    }
}

