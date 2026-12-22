package dev.coverhome;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

final class EventLog {
    private static final ArrayDeque<String> LINES = new ArrayDeque<>();

    private EventLog() {}

    static synchronized void add(String s) {
        LINES.add(new SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT).format(new Date()) + " " + s);
        if (LINES.size() > 80) LINES.removeFirst();
    }

    static synchronized String dump() {
        StringBuilder b = new StringBuilder();
        for (String s : LINES) b.append(s).append('\n');
        return b.toString();
    }
}
