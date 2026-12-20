package io.github.rainysanityy.rechner.engine;

/** Reine Anzeige-Formatierung: Dezimaltrennzeichen und optionale Tausendergruppen. */
public final class DisplayFormat {

    private DisplayFormat() {}

    /**
     * @param text       interner Ausdruck mit '.' als Dezimalpunkt
     * @param decimalSep Dezimaltrennzeichen der Anzeige
     * @param groupSep   Tausendertrennzeichen der Anzeige
     * @param grouping   ob ganzzahlige Anteile in Dreiergruppen gegliedert werden
     */
    public static String localize(String text, char decimalSep, char groupSep, boolean grouping) {
        StringBuilder out = new StringBuilder(text.length() + 8);
        int i = 0;
        int n = text.length();
        while (i < n) {
            char c = text.charAt(i);
            if (isDigit(c)) {
                int start = i;
                while (i < n && isDigit(text.charAt(i))) i++;
                if (grouping && !isExponent(text, start)) {
                    appendGrouped(out, text, start, i, groupSep);
                } else {
                    out.append(text, start, i);
                }
                if (i < n && text.charAt(i) == '.') {
                    out.append(decimalSep);
                    i++;
                    while (i < n && isDigit(text.charAt(i))) out.append(text.charAt(i++));
                }
            } else if (c == '.') {
                out.append(decimalSep);
                i++;
                while (i < n && isDigit(text.charAt(i))) out.append(text.charAt(i++));
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    /** Ziffern direkt hinter "E" oder "E−" sind ein Exponent und werden nicht gruppiert. */
    private static boolean isExponent(String text, int start) {
        int j = start - 1;
        if (j >= 0 && (text.charAt(j) == '-' || text.charAt(j) == '\u2212' || text.charAt(j) == '+')) j--;
        return j >= 0 && text.charAt(j) == 'E';
    }

    private static void appendGrouped(StringBuilder out, String text, int start, int end, char groupSep) {
        int len = end - start;
        for (int k = 0; k < len; k++) {
            if (k > 0 && (len - k) % 3 == 0) out.append(groupSep);
            out.append(text.charAt(start + k));
        }
    }
}
