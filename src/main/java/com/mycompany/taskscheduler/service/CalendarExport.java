package com.mycompany.taskscheduler.service;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskStatus;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Produces an iCalendar file using local, floating task times. */
public final class CalendarExport {
    private static final DateTimeFormatter LOCAL=DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss",java.util.Locale.ROOT);
    private static final DateTimeFormatter UTC=DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'",java.util.Locale.ROOT).withZone(ZoneOffset.UTC);
    private CalendarExport() {}

    public static String render(List<Task> tasks,Instant stamp){
        StringBuilder out=new StringBuilder();
        line(out,"BEGIN:VCALENDAR");line(out,"VERSION:2.0");line(out,"PRODID:-//Task Scheduler//Weekly Planner//EN");
        line(out,"CALSCALE:GREGORIAN");
        for(Task task:tasks){
            line(out,"BEGIN:VEVENT");line(out,"UID:"+task.id().toHexString()+"@taskscheduler.local");
            line(out,"DTSTAMP:"+UTC.format(stamp));line(out,"DTSTART:"+LOCAL.format(task.start()));line(out,"DTEND:"+LOCAL.format(task.end()));
            line(out,"SUMMARY:"+escape(task.title()));
            if(!task.notes().isBlank())line(out,"DESCRIPTION:"+escape(task.notes()));
            line(out,"STATUS:"+(task.status()==TaskStatus.SKIPPED?"CANCELLED":"CONFIRMED"));
            line(out,"X-TASK-SCHEDULER-STATUS:"+task.status().name());
            if(task.important())line(out,"PRIORITY:1");
            line(out,"END:VEVENT");
        }
        line(out,"END:VCALENDAR");return out.toString();
    }
    private static String escape(String value){
        return value.replace("\\","\\\\").replace("\r\n","\n").replace('\r','\n').replace("\n","\\n").replace(";","\\;").replace(",","\\,");
    }
    /** Fold content lines at 75 UTF-8 octets without splitting code points. */
    private static void line(StringBuilder out,String value){
        int bytes=0;
        for(int i=0;i<value.length();){
            int cp=value.codePointAt(i);String part=new String(Character.toChars(cp));int size=part.getBytes(StandardCharsets.UTF_8).length;
            if(bytes+size>75){out.append("\r\n ");bytes=1;}
            out.append(part);bytes+=size;i+=Character.charCount(cp);
        }
        out.append("\r\n");
    }
}
