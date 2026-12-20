package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.model.Task;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Computes reminder events independently of the UI and delivery storage. */
final class ReminderPlanner {
    enum Kind { UPCOMING, START, END }
    record Event(String key, Kind kind, String title, LocalDateTime time, boolean missed, org.bson.types.ObjectId taskId) {}
    static final Duration GRACE = Duration.ofMinutes(2);
    private static final Duration HISTORY = Duration.ofHours(24);

    static List<Event> due(List<Task> tasks, LocalDateTime now, int lead,
            boolean upcoming, boolean start, boolean end, Predicate<String> delivered) {
        List<Event> events = new ArrayList<>();
        for (Task task : tasks) {
            if(task.status()!=com.mycompany.taskscheduler.model.TaskStatus.PENDING)continue;
            if (upcoming && lead > 0) add(events, task, Kind.UPCOMING, task.start().minusMinutes(lead), now, delivered);
            if (start) add(events, task, Kind.START, task.start(), now, delivered);
            if (end) add(events, task, Kind.END, task.end(), now, delivered);
        }
        events.sort(Comparator.comparing(Event::time).thenComparing(e -> e.kind().ordinal()));
        return List.copyOf(events);
    }

    private static void add(List<Event> events, Task task, Kind kind, LocalDateTime time,
            LocalDateTime now, Predicate<String> delivered) {
        Duration age = Duration.between(time, now);
        if (age.isNegative() || age.compareTo(HISTORY) > 0) return;
        String key = task.id() + "/" + kind + "/" + time;
        boolean expiredUpcoming = kind == Kind.UPCOMING && !now.isBefore(task.start());
        if (!delivered.test(key)) events.add(new Event(key, kind, task.title(), time, expiredUpcoming || age.compareTo(GRACE) > 0,task.id()));
    }
}
