/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

public final class LikeImplementationHelper {
    private LikeImplementationHelper() {
    }

    public static boolean match(String str, String regex, int regexPosition, int strPosition, boolean caseSensitive) {
        boolean charMatches;
        if (strPosition == str.length() && regexPosition == regex.length()) {
            return true;
        }
        if (regexPosition >= regex.length()) {
            return false;
        }
        char cur = regex.charAt(regexPosition);
        if (strPosition >= str.length()) {
            if (cur == '%') {
                return LikeImplementationHelper.match(str, regex, regexPosition + 1, strPosition, caseSensitive);
            }
            return false;
        }
        switch (cur) {
            case '%': {
                boolean foundMatch = LikeImplementationHelper.match(str, regex, regexPosition, strPosition + 1, caseSensitive);
                if (!foundMatch) {
                    return LikeImplementationHelper.match(str, regex, regexPosition + 1, strPosition, caseSensitive);
                }
                return true;
            }
            case '_': {
                return LikeImplementationHelper.match(str, regex, regexPosition + 1, strPosition + 1, caseSensitive);
            }
        }
        if (!caseSensitive) {
            charMatches = LikeImplementationHelper.toUpper(cur) == LikeImplementationHelper.toUpper(str.charAt(strPosition));
        } else {
            boolean bl = charMatches = cur == str.charAt(strPosition);
        }
        if (charMatches) {
            return LikeImplementationHelper.match(str, regex, regexPosition + 1, strPosition + 1, caseSensitive);
        }
        return false;
    }

    private static char toUpper(char cur) {
        if (cur >= 'a' && cur <= 'z') {
            return (char)(cur + 65 - 97);
        }
        return cur;
    }
}

