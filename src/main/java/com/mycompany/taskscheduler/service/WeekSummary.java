package com.mycompany.taskscheduler.service;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskStatus;
import java.time.*;
import java.util.ArrayList;
import java.util.List;

public record WeekSummary(LocalDate monday,int tasks,int completed,int skipped,int pending,int important,
        long plannedMinutes,long completedMinutes,List<Day> days) {
    public record Day(LocalDate date,long plannedMinutes,long completedMinutes) {}

    public static WeekSummary calculate(LocalDate monday,List<Task> tasks){
        var from=monday.atStartOfDay();var until=monday.plusDays(7).atStartOfDay();
        int count=0,completed=0,skipped=0,pending=0,important=0;
        long planned=0,done=0;var days=new ArrayList<Day>();
        for(Task t:tasks){
            if(!Task.overlaps(from,until,t.start(),t.end()))continue;
            count++;if(t.important())important++;
            switch(t.status()){case COMPLETED -> completed++;case SKIPPED -> skipped++;case PENDING -> pending++;}
        }
        for(int i=0;i<7;i++){
            LocalDate date=monday.plusDays(i);var a=date.atStartOfDay();var b=date.plusDays(1).atStartOfDay();long dayPlanned=0,dayDone=0;
            for(Task t:tasks){
                var start=t.start().isAfter(a)?t.start():a;var end=t.end().isBefore(b)?t.end():b;
                if(!end.isAfter(start))continue;
                long minutes=Duration.between(start,end).toMinutes();dayPlanned+=minutes;
                if(t.status()==TaskStatus.COMPLETED)dayDone+=minutes;
            }
            days.add(new Day(date,dayPlanned,dayDone));planned+=dayPlanned;done+=dayDone;
        }
        return new WeekSummary(monday,count,completed,skipped,pending,important,planned,done,List.copyOf(days));
    }
}
