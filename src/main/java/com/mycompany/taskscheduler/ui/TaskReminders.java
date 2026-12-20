package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.service.TaskService;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.util.prefs.Preferences;
import javax.swing.*;

final class TaskReminders {
    static final Preferences PREFS=Preferences.userNodeForPackage(ScheduleFrame.class);
    private final ReminderHistory history=new ReminderHistory(PREFS.node("reminderHistory"));
    private final TaskService service;
    private final JFrame frame;
    private TrayIcon tray;
    private final ReminderCompanion companion;
    private java.util.List<com.mycompany.taskscheduler.model.Task> cached=java.util.List.of();
    private int ticks;
    private boolean timerCollapsed;
    private boolean exiting;
    private boolean checking;
    private java.util.Map<org.bson.types.ObjectId,LocalDateTime> activeEndAlarms=java.util.Map.of();
    private record CheckResult(java.util.List<com.mycompany.taskscheduler.model.Task> tasks,java.util.List<ReminderPlanner.Event> events) {}
    private LocalDate lastPruned;
    private static javax.sound.sampled.Clip activeClip;
    private static Process activeProcess;
    private static long playbackGeneration;
    TaskReminders(JFrame frame,TaskService service){
        this.frame=frame;this.service=service;
        companion=new ReminderCompanion(this::dismissCompanion,()->{timerCollapsed=false;updateCountdown();});
        if(SystemTray.isSupported())try{
            Dimension size=SystemTray.getSystemTray().getTrayIconSize();
            var icon=IconImages.icon("Logo.png",Math.max(1,size.width),Math.max(1,size.height));
            Image image=java.util.Objects.requireNonNull(icon).getImage();
            PopupMenu menu=new PopupMenu();MenuItem open=new MenuItem("Open Task Scheduler"),exit=new MenuItem("Exit");
            open.addActionListener(e->showWindow());exit.addActionListener(e->{exiting=true;frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.dispatchEvent(new WindowEvent(frame,WindowEvent.WINDOW_CLOSING));});menu.add(open);menu.add(exit);
            tray=new TrayIcon(image,"Task Scheduler",menu);tray.setImageAutoSize(true);tray.addActionListener(e->showWindow());SystemTray.getSystemTray().add(tray);
        }catch(Exception ignored){tray=null;}
        frame.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){
            if(!exiting&&tray!=null&&PREFS.getBoolean("reminderTray",true)){frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);frame.setVisible(false);return;}
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);stopAlarm();companion.shutdown();if(tray!=null)SystemTray.getSystemTray().remove(tray);
        }});
        new Timer(1000,e->{if(++ticks%15==0)check();updateCountdown();}).start();check();
    }
    private void dismissCompanion(){
        if(companion.isAlarm()){
            var completed=activeEndAlarms;activeEndAlarms=java.util.Map.of();stopAlarm();companionDismiss();
            if(!completed.isEmpty())new SwingWorker<Void,Void>(){
                protected Void doInBackground(){service.completeEnded(completed,LocalDateTime.now());return null;}
                protected void done(){try{get();refreshSchedule();check();}catch(Exception ex){JOptionPane.showMessageDialog(frame,"Could not save completion.","Task update",JOptionPane.WARNING_MESSAGE);}}
            }.execute();
        }
        else{timerCollapsed=true;updateCountdown();}
    }
    private void refreshSchedule(){if(frame instanceof ScheduleFrame schedule)schedule.refreshTasks();}
    private void companionDismiss(){companion.dismissAlarm();updateCountdown();}
    private void updateCountdown(){
        if(companion.isAlarm())return;
        if(!PREFS.getBoolean("reminderTimer",true)){companion.hideTimer();return;}
        LocalDateTime now=LocalDateTime.now();
        for(var task:cached)if(task.status()==com.mycompany.taskscheduler.model.TaskStatus.PENDING&&!now.isBefore(task.start())&&now.isBefore(task.end())){
            if(timerCollapsed){companion.showCompact("Task timer · "+task.title());return;}
            companion.showState("task","Task timer · "+task.title(),countdown(now,task.end()),false);return;
        }
        for(var task:cached)if(task.status()==com.mycompany.taskscheduler.model.TaskStatus.PENDING&&task.start().isAfter(now)&&task.start().toLocalDate().equals(now.toLocalDate())){
            if(timerCollapsed){companion.showCompact("Rest · Next task");return;}
            companion.showState("rest","Rest · Next task",countdown(now,task.start()),false);return;
        }
        companion.hideTimer();
    }
    private static String countdown(LocalDateTime now,LocalDateTime end){long seconds=Math.max(0,Duration.between(now,end).toSeconds());return String.format(java.util.Locale.ROOT,"%d:%02d:%02d",seconds/3600,(seconds/60)%60,seconds%60);}
    private void showWindow(){SwingUtilities.invokeLater(()->{
        frame.setExtendedState(frame.getExtendedState() & ~Frame.ICONIFIED);
        frame.setVisible(true);frame.toFront();frame.requestFocus();
    });}
    private void check(){
        if(checking)return;
        checking=true;
        new SwingWorker<CheckResult,Void>(){
            protected CheckResult doInBackground(){
                var now=LocalDateTime.now();var before=service.allTasks();
                var events=PREFS.getBoolean("remindersEnabled",true)?ReminderPlanner.due(before,now,PREFS.getInt("reminderMinutes",5),
                        PREFS.getBoolean("alarmUpcoming",true),PREFS.getBoolean("alarmStart",true),PREFS.getBoolean("alarmEnd",true),history::contains):java.util.List.<ReminderPlanner.Event>of();
                var after=service.skipOverdue(now.minus(ReminderPlanner.GRACE));
                return new CheckResult(after,events);
            }
            protected void done(){try{
                var result=get();var previous=cached;cached=result.tasks();
                if(!previous.equals(cached))refreshSchedule();
                LocalDate today=LocalDate.now();
                if(!today.equals(lastPruned)){history.entries();lastPruned=today;}
                if(!PREFS.getBoolean("remindersEnabled",true))return;
                var events=result.events();
                var live=new java.util.ArrayList<ReminderPlanner.Event>();
                for(var event:events){history.record(event);if(!event.missed()&&cached.stream().anyMatch(t->t.id().equals(event.taskId())&&t.status()==com.mycompany.taskscheduler.model.TaskStatus.PENDING))live.add(event);}
                if(!live.isEmpty())announce(live);
            }catch(Exception ignored){/* Retry on the next tick. */}finally{checking=false;}}
        }.execute();
    }
    private void announce(java.util.List<ReminderPlanner.Event> events){
        var ends=new java.util.HashMap<org.bson.types.ObjectId,LocalDateTime>();
        for(var event:events)if(event.kind()==ReminderPlanner.Kind.END)ends.put(event.taskId(),event.time());
        activeEndAlarms=java.util.Map.copyOf(ends);
        var primary=events.stream().filter(e->e.kind()==ReminderPlanner.Kind.START).findFirst().orElse(events.get(0));
        String message=events.stream().map(e->switch(e.kind()){
            case UPCOMING -> e.title()+" starts soon.";
            case START -> "Time to start "+e.title()+".";
            case END -> e.title()+" has ended.";
        }).collect(java.util.stream.Collectors.joining("\n"));
        if(PREFS.getBoolean("reminderSound",true))playEventAlarm(primary.kind());
        String state=primary.kind()==ReminderPlanner.Kind.END?"end":"start";
        String caption=events.size()>1?"Task reminders":switch(primary.kind()){
            case UPCOMING -> "Starting soon!";
            case START -> "Time to start!";
            case END -> "Task ended";
        };
        companion.showState(state,caption,events.size()>1?events.size()+" task updates":primary.title(),true);
        if(!ends.isEmpty())message+="\nStop & complete marks the finished task(s) complete.";
        companion.setAlarmDetails(message);companion.setCompletionAction(!ends.isEmpty());
        if(PREFS.getBoolean("reminderDesktop",true)){
            if(tray!=null)tray.displayMessage("Task reminder",message,TrayIcon.MessageType.INFO);
            else JOptionPane.showMessageDialog(frame,message,"Task reminder",JOptionPane.INFORMATION_MESSAGE);
        }
    }
    static void playEventAlarm(ReminderPlanner.Kind kind){
        String path=PREFS.get("reminderAudio","");
        if(!path.isBlank()){playAlarm(path);return;}
        playBuiltInAlarm(kind);
    }
    static void playBuiltInAlarm(ReminderPlanner.Kind kind){
        stopAlarm();
        final long generation; synchronized(TaskReminders.class){generation=playbackGeneration;}
        new SwingWorker<Void,Void>(){
            protected Void doInBackground(){try{
                var clip=javax.sound.sampled.AudioSystem.getClip();
                try(var input=ReminderSounds.tone(kind)){clip.open(input);}
                synchronized(TaskReminders.class){
                    if(generation!=playbackGeneration){clip.close();return null;}
                    activeClip=clip;clip.addLineListener(e->{if(e.getType()==javax.sound.sampled.LineEvent.Type.STOP)clip.close();});clip.start();
                }
            }catch(Exception ex){Toolkit.getDefaultToolkit().beep();}return null;}
        }.execute();
    }
    static synchronized void stopAlarm(){
        playbackGeneration++;
        if(activeClip!=null){activeClip.stop();activeClip.close();activeClip=null;}
        if(activeProcess!=null){activeProcess.destroy();activeProcess=null;}
    }
    static void playAlarm(String path){
        stopAlarm();
        final long generation; synchronized(TaskReminders.class){generation=playbackGeneration;}
        if(path==null||path.isBlank()){Toolkit.getDefaultToolkit().beep();return;}
        if(path.toLowerCase(java.util.Locale.ROOT).endsWith(".mp4")){
            new SwingWorker<Void,Void>(){
                protected Void doInBackground(){try{
                    // Windows Media Foundation supplies the MP4 audio decoder.
                    String script="Add-Type -AssemblyName PresentationCore; $player=New-Object System.Windows.Media.MediaPlayer; $player.Open([Uri]::new($env:TASK_SCHEDULER_AUDIO)); $player.Play(); $watch=[Diagnostics.Stopwatch]::StartNew(); while($watch.Elapsed.TotalSeconds -lt 600){[System.Windows.Threading.Dispatcher]::CurrentDispatcher.Invoke([Action]{},[System.Windows.Threading.DispatcherPriority]::Background); if($player.NaturalDuration.HasTimeSpan -and $player.Position -ge $player.NaturalDuration.TimeSpan){break}; Start-Sleep -Milliseconds 100}; $player.Close()";
                    String encoded=java.util.Base64.getEncoder().encodeToString(script.getBytes(java.nio.charset.StandardCharsets.UTF_16LE));
                    ProcessBuilder process=new ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-WindowStyle","Hidden","-EncodedCommand",encoded);
                    process.environment().put("TASK_SCHEDULER_AUDIO",new java.io.File(path).toURI().toString());
                    process.redirectError(ProcessBuilder.Redirect.DISCARD);process.redirectOutput(ProcessBuilder.Redirect.DISCARD);
                    Process child=process.start();synchronized(TaskReminders.class){if(generation!=playbackGeneration){child.destroy();return null;}activeProcess=child;}if(!child.waitFor(610,java.util.concurrent.TimeUnit.SECONDS))child.destroy();
                    else if(child.exitValue()!=0)Toolkit.getDefaultToolkit().beep();
                }catch(Exception ex){Toolkit.getDefaultToolkit().beep();}return null;}
            }.execute();return;
        }
        new SwingWorker<Void,Void>(){
            protected Void doInBackground(){try{
                var clip=javax.sound.sampled.AudioSystem.getClip();
                try(var input=javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.File(path))){clip.open(input);}
                synchronized(TaskReminders.class){if(generation!=playbackGeneration){clip.close();return null;}activeClip=clip;clip.addLineListener(e->{if(e.getType()==javax.sound.sampled.LineEvent.Type.STOP)clip.close();});clip.start();}
            }catch(Exception ex){Toolkit.getDefaultToolkit().beep();}return null;}
        }.execute();
    }
}
