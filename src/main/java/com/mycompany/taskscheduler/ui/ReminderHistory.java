package com.mycompany.taskscheduler.ui;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Persists delivery across restarts on this device. */
final class ReminderHistory {
    private final Preferences records;
    record Entry(LocalDateTime time, String description, boolean missed) {}
    ReminderHistory(Preferences records) { this.records = records; }
    private String key(String eventKey) {
        return UUID.nameUUIDFromBytes(eventKey.getBytes(StandardCharsets.UTF_8)).toString();
    }
    boolean contains(String eventKey) { return records.get(key(eventKey), null) != null; }
    void record(ReminderPlanner.Event event) {
        String title = Base64.getEncoder().encodeToString(event.title().getBytes(StandardCharsets.UTF_8));
        records.put(key(event.key()), event.time() + "|" + event.kind() + "|" + event.missed() + "|" + title);
        try { records.flush(); } catch (BackingStoreException ignored) { /* Preferences may be unavailable. */ }
    }
    List<Entry> entries() {
        List<Entry> result = new ArrayList<>();
        try {
            for (String key : records.keys()) {
                String[] parts = records.get(key, "").split("\\|", 4);
                try {
                    if (parts.length != 4) continue;
                    LocalDateTime time = LocalDateTime.parse(parts[0]);
                    if (time.isBefore(LocalDateTime.now().minusDays(30))) { records.remove(key); continue; }
                    String title = new String(Base64.getDecoder().decode(parts[3]), StandardCharsets.UTF_8);
                    result.add(new Entry(time, parts[1] + " · " + title, Boolean.parseBoolean(parts[2])));
                } catch (RuntimeException ignored) { /* Skip malformed records. */ }
            }
        } catch (BackingStoreException ignored) { }
        result.sort(Comparator.comparing(Entry::time).reversed());
        return List.copyOf(result);
    }
}
