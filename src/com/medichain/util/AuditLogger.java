package com.medichain.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class AuditLogger {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private static final StringBuffer auditTrail = new StringBuffer();

    private AuditLogger() {}

    public static void log(String actor, String action, String details) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String threadName = Thread.currentThread().getName();

        synchronized (auditTrail) {
            auditTrail.append("[")
                      .append(timestamp)
                      .append("] [Thread: ")
                      .append(threadName)
                      .append("] [")
                      .append(actor)
                      .append("] ")
                      .append(action)
                      .append(" -> ")
                      .append(details)
                      .append("\n");
        }
    }

    public static String getAuditTrail() {
        synchronized (auditTrail) {
            return auditTrail.toString();
        }
    }

    public static void clear() {
        synchronized (auditTrail) {
            auditTrail.setLength(0);
        }
    }
}
