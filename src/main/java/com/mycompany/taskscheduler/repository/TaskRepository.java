package com.mycompany.taskscheduler.repository;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskActivity;
import com.mycompany.taskscheduler.model.TaskStatus;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bson.Document;
import org.bson.json.JsonWriterSettings;
import org.bson.types.ObjectId;

/** Local JSON-backed task store and portable schedule-file reader/writer. */
public final class TaskRepository {
    private static final String FORMAT = "task-scheduler";
    private static final int VERSION = 1;
    private final Path dataFile;

    public TaskRepository() {
        String appData = System.getenv("APPDATA");
        Path base = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".taskscheduler")
                : Path.of(appData, "TaskScheduler");
        dataFile = base.resolve("tasks.json");
    }

    public TaskRepository(Path dataFile) { this.dataFile = dataFile; }

    public List<Task> forWeek(LocalDate monday) {
        LocalDateTime from = monday.atStartOfDay(), to = monday.plusDays(7).atStartOfDay();
        return allTasks().stream().filter(t -> t.start().isBefore(to) && t.end().isAfter(from)).toList();
    }

    public synchronized List<Task> allTasks() {
        if (!Files.exists(dataFile)) return List.of();
        try { return readTasks(dataFile); }
        catch (IOException | RuntimeException ex) { throw new IllegalStateException("Could not read the local schedule file.", ex); }
    }

    public synchronized Task findById(ObjectId id) {
        if (id == null) return null;
        return allTasks().stream().filter(t -> id.equals(t.id())).findFirst().orElse(null);
    }

    public synchronized boolean overlaps(ObjectId id, LocalDateTime start, LocalDateTime end) {
        return allTasks().stream().anyMatch(t -> !t.id().equals(id)
                && Task.overlaps(start, end, t.start(), t.end()));
    }

    public synchronized void save(Task task) {
        List<Task> all = new ArrayList<>(allTasks());
        Task withId = task.id() == null ? new Task(new ObjectId(), task.title(), task.notes(), task.start(), task.end(), task.important(), task.activities(),task.status(),task.seriesId()) : task;
        all.removeIf(t -> t.id().equals(withId.id()));
        all.add(withId);
        writeTasks(dataFile, all);
    }

    public synchronized void delete(ObjectId id) {
        List<Task> all = new ArrayList<>(allTasks());
        if (all.removeIf(t -> t.id().equals(id))) writeTasks(dataFile, all);
    }

    public synchronized long deleteMany(List<ObjectId> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        List<Task> all = new ArrayList<>(allTasks());
        int before = all.size();
        all.removeIf(t -> ids.contains(t.id()));
        int deleted = before - all.size();
        if (deleted > 0) writeTasks(dataFile, all);
        return deleted;
    }

    public List<Task> readTransferFile(Path file) {
        try { return readTasks(file); }
        catch (IOException | RuntimeException ex) { throw new IllegalArgumentException("That file is not a valid Task Scheduler schedule file.", ex); }
    }

    public synchronized void writeTransferFile(Path file) {
        writeTasks(file, allTasks());
    }

    public synchronized void replaceAll(List<Task> tasks) { writeTasks(dataFile, tasks); }

    private List<Task> readTasks(Path file) throws IOException {
        Document root = Document.parse(Files.readString(file, StandardCharsets.UTF_8));
        if (!FORMAT.equals(root.getString("format")) || !(root.get("version") instanceof Number version) || version.intValue() != VERSION)
            throw new IllegalArgumentException("Unsupported schedule file format.");
        Object raw = root.get("tasks");
        if (!(raw instanceof List<?> entries)) throw new IllegalArgumentException("Schedule file has no tasks list.");
        List<Task> tasks = new ArrayList<>();
        for (Object entry : entries) {
            if (!(entry instanceof Document d)) throw new IllegalArgumentException("Invalid task entry.");
            Object rawActivities = d.get("activities");
            List<TaskActivity> activities = new ArrayList<>();
            if (rawActivities instanceof List<?> list) for (Object value : list) {
                if (!(value instanceof Document a) || !(a.get("title") instanceof String title) || !(a.get("durationMinutes") instanceof Number duration))
                    throw new IllegalArgumentException("Invalid activity entry.");
                activities.add(new TaskActivity(title, duration.intValue()));
            }
            String id = d.getString("id"), title = d.getString("title"), notes = d.getString("notes");
            LocalDateTime start = LocalDateTime.parse(d.getString("start")), end = LocalDateTime.parse(d.getString("end"));
            if (id == null || !ObjectId.isValid(id) || title == null || notes == null || !d.containsKey("important"))
                throw new IllegalArgumentException("Task is missing required fields.");
            TaskStatus status=d.containsKey("status")?TaskStatus.valueOf(d.getString("status")):TaskStatus.PENDING;
            String series=d.getString("seriesId");
            tasks.add(new Task(new ObjectId(id), title, notes, start, end, Boolean.TRUE.equals(d.getBoolean("important")), activities,status,series==null?null:new ObjectId(series)));
        }
        return List.copyOf(tasks);
    }

    private void writeTasks(Path file, List<Task> tasks) {
        Path absolute = file.toAbsolutePath();
        Path parent = absolute.getParent();
        Path temporary = null;
        try {
            Files.createDirectories(parent);
            List<Document> entries = tasks.stream().sorted(Comparator.comparing(Task::start)).map(TaskRepository::taskDocument).toList();
            Document root = new Document("format", FORMAT).append("version", VERSION).append("tasks", entries);
            temporary = Files.createTempFile(parent, "tasks-", ".json.tmp");
            Files.writeString(temporary, root.toJson(JsonWriterSettings.builder().indent(true).build()), StandardCharsets.UTF_8);
            try { Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException ex) { throw new IllegalStateException("Could not save the schedule file.", ex); }
        finally { if (temporary != null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) { } }
    }

    private static Document taskDocument(Task task) {
        List<Document> activities = task.activities().stream().map(a -> new Document("title", a.title()).append("durationMinutes", a.durationMinutes())).toList();
        return new Document("id", task.id().toHexString()).append("title", task.title()).append("notes", task.notes())
                .append("start", task.start().toString()).append("end", task.end().toString())
                .append("important", task.important()).append("activities", activities).append("status",task.status().name())
                .append("seriesId",task.seriesId()==null?null:task.seriesId().toHexString());
    }
}
