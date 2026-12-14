package com.medichain.util;

import java.util.ArrayList;
import java.util.List;

public final class ConsoleTablePrinter {
    private ConsoleTablePrinter() {}

    public static void printTable(String title, String[] headers, List<String[]> rows) {
        if (headers == null || headers.length == 0) return;

        int cols = headers.length;
        int[] widths = new int[cols];

        for (int i = 0; i < cols; i++) {
            widths[i] = Math.max(widths[i], headers[i] != null ? headers[i].length() : 0);
        }

        if (rows != null) {
            for (String[] row : rows) {
                if (row == null) continue;
                for (int i = 0; i < Math.min(cols, row.length); i++) {
                    String val = row[i] != null ? row[i] : "";
                    widths[i] = Math.max(widths[i], val.length());
                }
            }
        }

        for (int i = 0; i < cols; i++) {
            widths[i] += 2;
        }

        StringBuilder divider = new StringBuilder("+");
        for (int w : widths) {
            divider.append("-".repeat(w)).append("+");
        }
        String sep = divider.toString();

        System.out.println("\n" + sep);
        String centeredTitle = centerString(title, sep.length() - 2);
        System.out.println("|" + centeredTitle + "|");
        System.out.println(sep);

        StringBuilder headerLine = new StringBuilder("|");
        for (int i = 0; i < cols; i++) {
            headerLine.append(String.format(" %-" + (widths[i] - 1) + "s|", headers[i]));
        }
        System.out.println(headerLine);
        System.out.println(sep);

        if (rows == null || rows.isEmpty()) {
            System.out.println("|" + centerString("No records found", sep.length() - 2) + "|");
        } else {
            for (String[] row : rows) {
                StringBuilder rowLine = new StringBuilder("|");
                for (int i = 0; i < cols; i++) {
                    String val = (row != null && i < row.length && row[i] != null) ? row[i] : "";
                    rowLine.append(String.format(" %-" + (widths[i] - 1) + "s|", val));
                }
                System.out.println(rowLine);
            }
        }
        System.out.println(sep + "\n");
    }

    private static String centerString(String s, int width) {
        if (s == null) s = "";
        if (s.length() >= width) return s.substring(0, width);
        int pad = width - s.length();
        int left = pad / 2;
        int right = pad - left;
        return " ".repeat(left) + s + " ".repeat(right);
    }
}
