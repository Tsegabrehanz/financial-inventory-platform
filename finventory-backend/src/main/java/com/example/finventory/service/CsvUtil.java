package com.example.finventory.service;

import java.util.ArrayList;
import java.util.List;

/**
 * CsvUtil
 *
 * <p><b>Responsibility:</b> a minimal, dependency-free CSV line parser -
 * deliberately not a full RFC 4180 implementation, but handles the two
 * things that matter in practice: comma-separated fields, and
 * double-quoted fields that may themselves contain commas (with {@code
 * ""} as an escaped quote inside a quoted field). No external CSV
 * library dependency was added specifically to avoid introducing another
 * unverified Maven dependency in an environment that cannot reach Maven
 * Central to test-compile against it - see the project README.</p>
 *
 * <p>Known limitation: does not support embedded newlines within a
 * quoted field (a field cannot span multiple lines). Acceptable for the
 * simple, single-row-per-record inventory/transaction CSV formats this
 * project imports.</p>
 */
public final class CsvUtil {

    private CsvUtil() {
    }

    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (inQuotes) {
                if (c == '"') {
                    boolean nextIsQuote = i + 1 < line.length() && line.charAt(i + 1) == '"';
                    if (nextIsQuote) {
                        current.append('"');
                        i++; // skip the escaped quote's second character
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString().trim());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }
}
