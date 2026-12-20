package com.mycompany.taskscheduler.model;

import java.time.LocalDateTime;
import java.util.List;
import org.bson.types.ObjectId;

public record Task(ObjectId id, String title, String notes, LocalDateTime start, LocalDateTime end, boolean important, List<TaskActivity> activities, TaskStatus status, ObjectId seriesId) {
    public Task(ObjectId id, String title, String notes, LocalDateTime start, LocalDateTime end, boolean important, List<TaskActivity> activities) {
        this(id,title,notes,start,end,important,activities,TaskStatus.PENDING,null);
    }
    public Task(ObjectId id, String title, String notes, LocalDateTime start, LocalDateTime end, boolean important, List<TaskActivity> activities, TaskStatus status) {
        this(id,title,notes,start,end,important,activities,status,null);
    }
    public Task { activities=activities==null?List.of():List.copyOf(activities); status=status==null?TaskStatus.PENDING:status; }
    public Task withStatus(TaskStatus next) { return new Task(id,title,notes,start,end,important,activities,next,seriesId); }
    /** Time blocks are half-open, so a task may start when another ends. */
    public static boolean overlaps(LocalDateTime start, LocalDateTime end, LocalDateTime otherStart, LocalDateTime otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }
}
