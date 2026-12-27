package com.courierdesk.shipment;

import java.util.ArrayList;
import java.util.List;

/** Minimal RFC 4180 reader and writer. */
public final class Csv {
    private Csv() {}

    public static List<List<String>> parse(String text) {
        var rows = new ArrayList<List<String>>();
        var row = new ArrayList<String>();
        var cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c != '"') cell.append(c);
                else if (i + 1 < text.length() && text.charAt(i + 1) == '"') { cell.append('"'); i++; }
                else quoted = false;
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(cell.toString().trim());
                cell.setLength(0);
            } else if (c == '\n') {
                row.add(cell.toString().trim());
                cell.setLength(0);
                if (row.stream().anyMatch(s -> !s.isEmpty())) rows.add(List.copyOf(row));
                row.clear();
            } else if (c != '\r' && c != '\uFEFF') {
                cell.append(c);
            }
        }
        row.add(cell.toString().trim());
        if (row.stream().anyMatch(s -> !s.isEmpty())) rows.add(List.copyOf(row));
        return rows;
    }

    public static String line(List<String> cells) {
        var out = new ArrayList<String>();
        for (String c : cells) {
            String v = c == null ? "" : c;
            // stop spreadsheet programs from running a cell as a formula
            if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) v = "'" + v;
            out.add("\"" + v.replace("\"", "\"\"") + "\"");
        }
        return String.join(",", out) + "\n";
    }
}
