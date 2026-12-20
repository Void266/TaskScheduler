package com.mycompany.taskscheduler.service;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskActivity;
import com.mycompany.taskscheduler.model.TaskStatus;
import com.mycompany.taskscheduler.repository.TaskRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bson.types.ObjectId;

public final class TaskService {
    public enum ImportMode { MERGE, REPLACE }
    public enum Repeat { DAILY, WEEKLY }
    public static final int TITLE_MAX=100, NOTES_MAX=500;
    private final TaskRepository repository;
    public TaskService(TaskRepository repository){this.repository=repository;}
    public List<Task> forWeek(LocalDate monday){return repository.forWeek(monday);}
    public WeekSummary weekSummary(LocalDate monday){return WeekSummary.calculate(monday,repository.forWeek(monday));}
    public void exportCalendar(LocalDate monday,Path file){
        String calendar=CalendarExport.render(repository.forWeek(monday),java.time.Instant.now());
        try{java.nio.file.Files.writeString(file,calendar,java.nio.charset.StandardCharsets.UTF_8);}
        catch(java.io.IOException ex){throw new IllegalStateException("Could not write the calendar file.",ex);}
    }
    public List<Task> allTasks(){return repository.allTasks();}
    public List<Task> search(String query,TaskStatus status,boolean importantOnly){
        String term=query==null?"":query.strip().toLowerCase(java.util.Locale.ROOT);
        return repository.allTasks().stream().filter(t->status==null||t.status()==status)
                .filter(t->!importantOnly||t.important())
                .filter(t->t.title().toLowerCase(java.util.Locale.ROOT).contains(term)||t.notes().toLowerCase(java.util.Locale.ROOT).contains(term))
                .sorted(java.util.Comparator.comparing(Task::start)).toList();
    }
    public void exportTasks(Path file){repository.writeTransferFile(file);}
    public synchronized void importTasks(Path file,ImportMode mode){
        List<Task> imported=repository.readTransferFile(file);
        Map<ObjectId,Task> combined=new LinkedHashMap<>();
        if(mode==ImportMode.MERGE)for(Task task:repository.allTasks())combined.put(task.id(),task);
        for(Task task:imported){validateImported(task);combined.put(task.id(),task);}
        List<Task> result=List.copyOf(combined.values());
        for(int i=0;i<result.size();i++)for(int j=i+1;j<result.size();j++){
            Task a=result.get(i),b=result.get(j);
            if(Task.overlaps(a.start(),a.end(),b.start(),b.end()))
                throw new IllegalArgumentException("Import would create overlapping tasks. Choose Replace, or remove conflicting tasks before merging.");
        }
        repository.replaceAll(result);
    }
    private void validateImported(Task task){
        if(task.title()==null||task.title().isBlank()||task.title().length()>TITLE_MAX)throw new IllegalArgumentException("Import contains a task with an invalid title.");
        if(task.notes()==null||task.notes().length()>NOTES_MAX)throw new IllegalArgumentException("Import contains notes longer than 500 characters.");
        if(task.start()==null||task.end()==null||!task.end().isAfter(task.start())||task.start().getSecond()!=0||task.end().getSecond()!=0)
            throw new IllegalArgumentException("Import contains an invalid task time range.");
        validateActivities(task.activities(),java.time.Duration.between(task.start(),task.end()).toMinutes());
    }
    public synchronized Task save(ObjectId id,String title,String notes,LocalDateTime start,LocalDateTime end,boolean important){
        validateDetails(title,notes,start,end);
        title=title.strip(); notes=notes==null?"":notes.strip();
        Task existing=id==null?null:repository.findById(id);
        if(id!=null&&existing==null)throw new IllegalArgumentException("The selected task no longer exists.");
        if(repository.overlaps(id,start,end))throw new IllegalArgumentException("This task overlaps another task.");
        List<TaskActivity> activities=existing==null?List.of():existing.activities();
        validateActivities(activities,java.time.Duration.between(start,end).toMinutes());
        Task t=new Task(id==null?new ObjectId():id,title,notes,start,end,important,activities,
                existing==null?TaskStatus.PENDING:existing.status(),existing==null?null:existing.seriesId());
        repository.save(t);return t;
    }
    private void validateDetails(String title,String notes,LocalDateTime start,LocalDateTime end){
        title=title==null?"":title.strip(); notes=notes==null?"":notes.strip();
        if(title.isEmpty()||title.length()>TITLE_MAX)throw new IllegalArgumentException("Title is required (maximum 100 characters).");
        if(notes.length()>NOTES_MAX)throw new IllegalArgumentException("Notes must be 500 characters or fewer.");
        if(start==null||end==null||!end.isAfter(start))throw new IllegalArgumentException("End time must be after start time.");
        if(start.getSecond()!=0||start.getNano()!=0||end.getSecond()!=0||end.getNano()!=0)throw new IllegalArgumentException("Choose times to the nearest minute.");
    }
    /** Creates a finite series. Each occurrence can subsequently be edited independently. */
    public synchronized List<Task> createSeries(String title,String notes,LocalDateTime start,LocalDateTime end,boolean important,Repeat repeat,int count){
        validateDetails(title,notes,start,end);
        if(repeat==null||count<2||count>52)throw new IllegalArgumentException("Choose a repeat interval and 2–52 occurrences.");
        var all=new java.util.ArrayList<>(repository.allTasks());
        var created=new java.util.ArrayList<Task>();ObjectId seriesId=new ObjectId();
        for(int i=0;i<count;i++){
            long days=(long)i*(repeat==Repeat.WEEKLY?7:1);
            var s=start.plusDays(days);var e=end.plusDays(days);
            if(all.stream().anyMatch(t->Task.overlaps(s,e,t.start(),t.end())))
                throw new IllegalArgumentException("A repeated occurrence overlaps another task on "+s.toLocalDate()+". No tasks were created.");
            Task task=new Task(new ObjectId(),title.strip(),notes==null?"":notes.strip(),s,e,important,List.of(),TaskStatus.PENDING,seriesId);
            all.add(task);created.add(task);
        }
        repository.replaceAll(all);return List.copyOf(created);
    }
    public synchronized void setStatus(ObjectId id,TaskStatus status){
        Task task=repository.findById(id);
        if(task==null||status==null)throw new IllegalArgumentException("Choose an existing task and status.");
        repository.save(task.withStatus(status));
    }
    /** Acknowledges an end alarm even if its grace period elapsed while it was visible. */
    public synchronized void completeEnded(Map<ObjectId,LocalDateTime> alarms,LocalDateTime now){
        var all=new java.util.ArrayList<>(repository.allTasks());boolean changed=false;
        for(int i=0;i<all.size();i++){
            Task t=all.get(i);
            if((t.status()==TaskStatus.PENDING||t.status()==TaskStatus.SKIPPED)&&t.end().equals(alarms.get(t.id()))&&!now.isBefore(t.end())){
                all.set(i,t.withStatus(TaskStatus.COMPLETED));changed=true;
            }
        }
        if(changed)repository.replaceAll(all);
    }
    /** An overdue pending task has no recorded completion acknowledgment. */
    public synchronized List<Task> skipOverdue(LocalDateTime cutoff){
        var all=new java.util.ArrayList<>(repository.allTasks());boolean changed=false;
        for(int i=0;i<all.size();i++){
            Task t=all.get(i);
            if(t.status()==TaskStatus.PENDING&&t.end().isBefore(cutoff)){
                all.set(i,t.withStatus(TaskStatus.SKIPPED));changed=true;
            }
        }
        if(changed)repository.replaceAll(all);
        return List.copyOf(all);
    }
    public synchronized Task saveActivities(ObjectId id,List<TaskActivity> activities){
        if(id==null)throw new IllegalArgumentException("Save the task time block before adding activities.");
        Task task=repository.findById(id);if(task==null)throw new IllegalArgumentException("The selected task no longer exists.");
        List<TaskActivity> safe=activities==null?List.of():List.copyOf(activities);
        validateActivities(safe,java.time.Duration.between(task.start(),task.end()).toMinutes());
        Task updated=new Task(task.id(),task.title(),task.notes(),task.start(),task.end(),task.important(),safe,task.status(),task.seriesId());repository.save(updated);return updated;
    }
    private void validateActivities(List<TaskActivity> activities,long availableMinutes){
        long total=0;
        for(TaskActivity activity:activities){
            String title=activity.title()==null?"":activity.title().strip();
            if(title.isEmpty()||title.length()>100)throw new IllegalArgumentException("Each activity needs a name of 1–100 characters.");
            if(activity.durationMinutes()<=0)throw new IllegalArgumentException("Activity duration must be at least one minute.");
            total+=activity.durationMinutes();if(total>availableMinutes)throw new IllegalArgumentException("Activity durations exceed the selected task time block.");
        }
    }
    public synchronized void delete(ObjectId id){if(id==null)throw new IllegalArgumentException("Choose a task first.");repository.delete(id);}
    public synchronized long deleteMany(List<ObjectId> ids){if(ids==null||ids.isEmpty())return 0;return repository.deleteMany(List.copyOf(ids));}
    public synchronized List<Task> deleteWithSnapshot(List<ObjectId> ids,boolean entireSeries){
        if(ids==null||ids.isEmpty())return List.of();
        var all=repository.allTasks();var series=new java.util.HashSet<ObjectId>();
        if(entireSeries)for(Task t:all)if(ids.contains(t.id())&&t.seriesId()!=null)series.add(t.seriesId());
        var removed=all.stream().filter(t->ids.contains(t.id())||(t.seriesId()!=null&&series.contains(t.seriesId()))).toList();
        repository.deleteMany(removed.stream().map(Task::id).toList());return removed;
    }
    public synchronized void restore(List<Task> removed){
        var all=new java.util.ArrayList<>(repository.allTasks());
        for(Task task:removed){
            if(all.stream().anyMatch(t->t.id().equals(task.id())||Task.overlaps(task.start(),task.end(),t.start(),t.end())))
                throw new IllegalArgumentException("A restored task conflicts with the current schedule. Nothing was restored.");
            all.add(task);
        }
        repository.replaceAll(all);
    }
}
