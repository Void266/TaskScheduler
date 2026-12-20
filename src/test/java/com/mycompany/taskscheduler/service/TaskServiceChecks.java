package com.mycompany.taskscheduler.service;

import com.mycompany.taskscheduler.model.TaskActivity;
import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskStatus;
import com.mycompany.taskscheduler.repository.TaskRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Integration checks using temporary files, run by Maven during the test phase. */
public final class TaskServiceChecks {
    public static void main(String[] args) throws Exception {
        checkReports();
        Path directory = Files.createTempDirectory("task-scheduler-checks-");
        Path local = directory.resolve("local.json");
        Path transfer = directory.resolve("transfer.json");
        Path other = directory.resolve("other.json");
        Path conflict = directory.resolve("conflict.json");
        try {
            TaskService service = new TaskService(new TaskRepository(local));
            var start = LocalDateTime.of(2026, 12, 20, 23, 0);
            service.save(null, "Night", "notes", start, start.plusHours(2), true);
            var night = service.allTasks().get(0);
            check(service.forWeek(LocalDate.of(2026, 12, 21)).size() == 1, "overnight task crosses week boundary");
            rejects(() -> service.save(null, "Conflict", "", start.plusHours(1), start.plusHours(3), false));
            service.save(null, "Next", "", start.plusHours(2), start.plusHours(3), false);
            service.save(null, "Before", "", start.minusHours(1), start, false);
            check(service.allTasks().size() == 3, "adjacent tasks accepted");
            service.save(night.id(), "Night edited", "notes", start, start.plusHours(2), true);
            service.saveActivities(night.id(), List.of(new TaskActivity("Study", 90)));
            rejects(() -> service.saveActivities(night.id(), List.of(new TaskActivity("Too long", 121))));
            rejects(() -> service.save(night.id(), "Short", "", start, start.plusMinutes(60), true));
            service.exportTasks(transfer);
            TaskService destination = new TaskService(new TaskRepository(other));
            destination.importTasks(transfer, TaskService.ImportMode.REPLACE);
            check(destination.allTasks().equals(service.allTasks()), "export and import preserve tasks and activities");
            destination.importTasks(transfer, TaskService.ImportMode.MERGE);
            check(destination.allTasks().size() == 3, "merge updates matching IDs");
            new TaskRepository(conflict).replaceAll(List.of(night,
                    new Task(new org.bson.types.ObjectId(), "Overlap", "", start.plusHours(1), start.plusHours(3), false, List.of())));
            rejects(() -> destination.importTasks(conflict, TaskService.ImportMode.REPLACE));
            check(destination.allTasks().size() == 3, "rejected import leaves existing tasks intact");
            check(destination.deleteMany(List.of(night.id())) == 1, "bulk delete count");
            check(destination.allTasks().size() == 2, "bulk delete persists");
            destination.delete(destination.allTasks().get(0).id());
            check(destination.allTasks().size() == 1, "single delete persists");
            var series=destination.createSeries("Practice","piano",start.plusDays(2),start.plusDays(2).plusHours(1),true,TaskService.Repeat.WEEKLY,3);
            check(series.size()==3&&series.get(2).start().equals(start.plusDays(16)),"weekly recurrence dates");
            check(series.get(0).seriesId().equals(series.get(2).seriesId()),"series identity");
            destination.setStatus(series.get(0).id(),TaskStatus.COMPLETED);
            destination.save(series.get(0).id(),"Practice edited","piano",series.get(0).start(),series.get(0).end(),true);
            check(destination.search("piano",TaskStatus.COMPLETED,true).size()==1,"status retained and searchable");
            var removed=destination.deleteWithSnapshot(List.of(series.get(0).id()),true);
            check(removed.size()==3,"series deletion");
            destination.restore(removed);
            check(destination.search("Practice",null,true).size()==3,"restore series");
            var single=destination.deleteWithSnapshot(List.of(series.get(1).id()),false);
            destination.save(null,"Replacement","",series.get(1).start(),series.get(1).end(),false);
            rejects(()->destination.restore(single));
            check(destination.search("Replacement",null,false).size()==1,"conflicting restore leaves schedule intact");
            rejects(()->destination.createSeries("Conflict","",series.get(1).start().minusWeeks(1),series.get(1).end().minusWeeks(1),false,TaskService.Repeat.WEEKLY,2));
            destination.exportTasks(transfer);
            var copy=new TaskService(new TaskRepository(local));
            copy.importTasks(transfer,TaskService.ImportMode.REPLACE);
            check(copy.allTasks().equals(destination.allTasks()),"status and series survive transfer");
            var pending=copy.save(null,"Alarm test","",start.plusDays(30),start.plusDays(30).plusHours(1),false);
            copy.completeEnded(java.util.Map.of(pending.id(),pending.end()),pending.end().minusMinutes(1));
            check(copy.search("Alarm test",TaskStatus.PENDING,false).size()==1,"cannot complete before end");
            copy.completeEnded(java.util.Map.of(pending.id(),pending.end().plusMinutes(1)),pending.end().plusMinutes(1));
            check(copy.search("Alarm test",TaskStatus.PENDING,false).size()==1,"stale alarm cannot complete edited task");
            copy.completeEnded(java.util.Map.of(pending.id(),pending.end()),pending.end());
            copy.skipOverdue(pending.end().plusMinutes(10));
            check(copy.search("Alarm test",TaskStatus.COMPLETED,false).size()==1,"acknowledged task stays completed");
            var missed=copy.save(null,"Missed test","",start.plusDays(31),start.plusDays(31).plusHours(1),false);
            copy.skipOverdue(missed.end().minusSeconds(1));
            check(copy.search("Missed test",TaskStatus.PENDING,false).size()==1,"within grace remains pending");
            copy.skipOverdue(missed.end().plusSeconds(1));
            check(copy.search("Missed test",TaskStatus.SKIPPED,false).size()==1,"unacknowledged task becomes skipped");
            System.out.println("Task service checks passed.");
        } finally {
            Files.deleteIfExists(local);
            Files.deleteIfExists(transfer);
            Files.deleteIfExists(other);
            Files.deleteIfExists(conflict);
            Files.deleteIfExists(directory);
        }
    }

    private static void checkReports(){
        var monday=LocalDate.of(2026,12,21);var midnight=monday.atStartOfDay();
        var first=new Task(new org.bson.types.ObjectId(),"Study, math; "+"é".repeat(70),"Line 1\nLine 2",midnight.minusMinutes(30),midnight.plusMinutes(45),true,List.of(),TaskStatus.COMPLETED);
        var second=new Task(new org.bson.types.ObjectId(),"Practice","",midnight.plusDays(6).plusHours(23),midnight.plusDays(7).plusMinutes(30),false,List.of(),TaskStatus.SKIPPED);
        var third=new Task(new org.bson.types.ObjectId(),"Pending","",midnight.plusDays(1),midnight.plusDays(1).plusMinutes(30),false,List.of());
        var summary=WeekSummary.calculate(monday,List.of(first,second,third));
        check(summary.tasks()==3&&summary.completed()==1&&summary.skipped()==1&&summary.pending()==1&&summary.important()==1,"weekly status counts");
        check(summary.plannedMinutes()==135&&summary.completedMinutes()==45,"week-clipped durations");
        check(summary.days().get(0).plannedMinutes()==45&&summary.days().get(6).plannedMinutes()==60,"daily durations");
        String ics=CalendarExport.render(List.of(first,second),java.time.Instant.parse("2026-12-21T12:00:00Z"));
        check(ics.startsWith("BEGIN:VCALENDAR\r\n")&&ics.endsWith("END:VCALENDAR\r\n"),"calendar envelope");
        check(ics.contains("DTSTAMP:20261221T120000Z")&&ics.contains("STATUS:CANCELLED"),"calendar metadata");
        String unfolded=ics.replace("\r\n ","");
        check(unfolded.contains("SUMMARY:Study\\, math\\; ")&&unfolded.contains("DESCRIPTION:Line 1\\nLine 2"),"calendar text escaping");
        for(String line:ics.split("\r\n"))check(line.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=75,"UTF-8 calendar line folding");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private static void rejects(Runnable action) {
        try { action.run(); }
        catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("Expected validation to reject the operation");
    }
}
