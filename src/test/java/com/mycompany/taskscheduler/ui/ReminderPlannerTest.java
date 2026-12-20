package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.model.Task;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import org.bson.types.ObjectId;

/** Run with assertions enabled after compiling test sources. */
public final class ReminderPlannerTest {
    public static void main(String[] args) {
        var start = LocalDateTime.of(2026, 12, 20, 10, 0);
        var first = new Task(new ObjectId(), "Physics", "", start, start.plusHours(1), false, List.of());
        var second = new Task(new ObjectId(), "Math", "", start.plusHours(1), start.plusHours(2), false, List.of());
        var tasks = List.of(first, second);
        var seen = new HashSet<String>();
        var early = ReminderPlanner.due(tasks, start.minusMinutes(5), 5, true, true, true, seen::contains);
        assert early.size() == 1 && early.get(0).kind() == ReminderPlanner.Kind.UPCOMING && !early.get(0).missed();
        early.forEach(e -> seen.add(e.key()));
        assert ReminderPlanner.due(tasks, start.minusMinutes(4), 5, true, true, true, seen::contains).isEmpty();
        var atStart = ReminderPlanner.due(tasks, start, 5, true, true, true, seen::contains);
        assert atStart.size() == 1 && atStart.get(0).kind() == ReminderPlanner.Kind.START;
        atStart.forEach(e -> seen.add(e.key()));
        var boundary = ReminderPlanner.due(tasks, start.plusHours(1), 5, false, true, true, seen::contains);
        assert boundary.size() == 2 && boundary.stream().noneMatch(ReminderPlanner.Event::missed);
        assert boundary.stream().anyMatch(e -> e.kind() == ReminderPlanner.Kind.END);
        assert boundary.stream().anyMatch(e -> e.kind() == ReminderPlanner.Kind.START);
        var late = ReminderPlanner.due(tasks, start.plusMinutes(3), 0, true, true, false, key -> false);
        assert late.size() == 1 && late.get(0).missed();
        assert ReminderPlanner.due(tasks, start.plusDays(2), 5, true, true, true, key -> false).isEmpty();
        assert ReminderPlanner.due(tasks, start, 0, false, false, false, key -> false).isEmpty();
        var completed=first.withStatus(com.mycompany.taskscheduler.model.TaskStatus.COMPLETED);
        assert ReminderPlanner.due(List.of(completed),start,5,true,true,true,key->false).isEmpty();
        System.out.println("Reminder planner checks passed.");
    }
}
