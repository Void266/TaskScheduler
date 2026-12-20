package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskStatus;
import com.mycompany.taskscheduler.service.TaskService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.nio.file.Path;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

public final class ScheduleFrame extends JFrame {
    private record AdvancedDisplayRow(LocalTime time,Task task) {}
    private static final int DEFAULT_ROWS=5, ROW_MIN=1, ROW_MAX=48, SLOT_MINUTES=30;
    private static final String[] THEMES={"Rose", "Ocean", "Forest", "Lavender", "Sunset", "Slate"};
    private final TaskService service; private final Preferences preferences=Preferences.userNodeForPackage(ScheduleFrame.class);
    private final JLabel heading=new JLabel("",SwingConstants.CENTER),status=new JLabel(" ");
    private final JLabel selectedDayLabel=new JLabel(" ");
    private final BackgroundPanel grid=new BackgroundPanel();
    private final BackgroundPanel nav=new BackgroundPanel();
    private final BackgroundPanel page=new BackgroundPanel();
    private final BackgroundPanel top=new BackgroundPanel();
    private final JScrollPane scheduleScroll=new JScrollPane(grid);
    private LocalDate monday=LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    private List<Task> tasks=List.of(); private int rowCount; private boolean automatic,advanced,twentyFourHour; private LocalTime firstTime; private String theme; private int selectedDayIndex;
    private final java.util.Deque<List<Task>> undoDeletes=new java.util.ArrayDeque<>();
    public ScheduleFrame(TaskService service){
        super("Task Scheduler");setUndecorated(true);LogoAssets.applyWindowIcon(this);this.service=service;rowCount=clamp(preferences.getInt("rowCount",DEFAULT_ROWS),ROW_MIN,ROW_MAX);automatic=preferences.getBoolean("automaticTime",true);advanced=preferences.getBoolean("advancedMode",false);twentyFourHour=preferences.getBoolean("twentyFourHour",false);firstTime=parseTime(preferences.get("firstTime","08:00"));theme=preferences.get("theme","Rose");if(!List.of(THEMES).contains(theme))theme="Rose";applyBackgroundImages(preferences.get("backgroundImage",""),preferences.get("backgroundMode","Main background"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);setMinimumSize(new Dimension(900,480));setLayout(new BorderLayout(8,8));
        nav.setLayout(new GridLayout(0,1,3,3));JPanel navigation=new JPanel(),controls=new JPanel(new BorderLayout());JPanel leftControls=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT)),rightControls=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));JButton prev=new JButton("‹ Previous week"),next=new JButton("Next week ›"),today=new JButton("Today"),add=new JButton("＋ Add task"),addRow=new JButton("＋ Add row"),removeRow=new JButton("− Remove row"),settings=new JButton("⚙ Settings"),clear=new JButton("Clear");
        JLabel logo=LogoAssets.label(34,34);logo.setToolTipText("Task Scheduler");navigation.add(logo);navigation.add(prev);navigation.add(today);navigation.add(next);navigation.add(heading);leftControls.add(add);leftControls.add(addRow);leftControls.add(removeRow);leftControls.add(selectedDayLabel);rightControls.add(settings);rightControls.add(clear);controls.add(leftControls,BorderLayout.WEST);controls.add(rightControls,BorderLayout.EAST);nav.add(navigation);nav.add(controls);
        JButton history=new JButton("History");rightControls.add(history,1);
        JButton search=new JButton("Search"),undo=new JButton("Undo delete");rightControls.add(search);rightControls.add(undo);
        JButton reports=new JButton("Reports");rightControls.add(reports);
        reports.addActionListener(e->{javax.swing.JPopupMenu menu=new javax.swing.JPopupMenu();
            addMenuItem(menu,"Weekly summary",this::showWeekSummary);addMenuItem(menu,"Export week to calendar (.ics)",this::exportCalendar);
            menu.show(reports,0,reports.getHeight());});
        search.addActionListener(e->openSearch());undo.addActionListener(e->undoDelete());
        history.addActionListener(e->ReminderHistoryDialog.show(this));
        prev.addActionListener(e->{monday=monday.minusWeeks(1);load();});next.addActionListener(e->{monday=monday.plusWeeks(1);load();});today.addActionListener(e->{monday=LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));load();});add.addActionListener(e->{LocalDate day=advanced?monday.plusDays(selectedDayIndex):LocalDate.now();List<LocalTime> times=advanced?advancedTimes(selectedDayIndex):List.of(firstTime);edit(null,day,times.isEmpty()?firstTime:times.get(0));});settings.addActionListener(e->openSettings());clear.addActionListener(e->openClearDialog());
        addRow.addActionListener(e->changeRows(1));removeRow.addActionListener(e->changeRows(-1));
        navigation.setOpaque(false);controls.setOpaque(false);leftControls.setOpaque(false);rightControls.setOpaque(false);page.setLayout(new BorderLayout(8,8));scheduleScroll.setOpaque(false);scheduleScroll.getViewport().setOpaque(false);grid.setOpaque(false);status.setOpaque(false);applyTheme();grid.setBorder(BorderFactory.createEmptyBorder(4,4,4,4));scheduleScroll.getVerticalScrollBar().setUnitIncrement(48);scheduleScroll.getVerticalScrollBar().setBlockIncrement(240);scheduleScroll.getHorizontalScrollBar().setUnitIncrement(96);scheduleScroll.getHorizontalScrollBar().setBlockIncrement(320);top.setLayout(new BorderLayout());top.add(new WindowTitleBar(this),BorderLayout.NORTH);top.add(nav,BorderLayout.CENTER);page.add(top,BorderLayout.NORTH);page.add(scheduleScroll,BorderLayout.CENTER);status.setBorder(BorderFactory.createEmptyBorder(4,8,8,8));page.add(status,BorderLayout.SOUTH);setContentPane(page);WindowTitleBar.enableResize(this,page);
        Dimension screen=java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
        setSize(Math.min(1200,screen.width),Math.min(760,screen.height));setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);load();new TaskReminders(this,service);
    }
    private static int clamp(int n,int min,int max){return Math.max(min,Math.min(max,n));}
    private void changeRows(int delta){if(advanced){String key="advanced.rowCount."+selectedDayIndex;int current=clamp(preferences.getInt(key,rowCount),ROW_MIN,ROW_MAX);int n=clamp(current+delta,ROW_MIN,ROW_MAX);if(n!=current){preferences.putInt(key,n);render();}return;}int n=clamp(rowCount+delta,ROW_MIN,ROW_MAX);if(n!=rowCount){rowCount=n;preferences.putInt("rowCount",n);render();}}
    private void openSettings(){ScheduleSettingsDialog dialog=new ScheduleSettingsDialog(this,automatic,firstTime,theme,advanced,twentyFourHour,preferences.get("backgroundImage",""),preferences.get("backgroundMode","Main background"));dialog.setVisible(true);var next=dialog.result();if(next!=null){automatic=next.automatic();firstTime=next.firstTime();theme=next.theme();advanced=next.advanced();twentyFourHour=next.twentyFourHour();preferences.putBoolean("automaticTime",automatic);preferences.put("firstTime",firstTime.format(DateTimeFormatter.ofPattern("HH:mm")));preferences.put("theme",theme);preferences.putBoolean("advancedMode",advanced);preferences.putBoolean("twentyFourHour",twentyFourHour);preferences.put("backgroundImage",next.backgroundImage()==null?"":next.backgroundImage());preferences.put("backgroundMode",next.backgroundMode());applyBackgroundImages(next.backgroundImage(),next.backgroundMode());applyTheme();render();if("import".equals(next.action()))importSchedule();else if("export".equals(next.action()))exportSchedule();}}
    private void applyBackgroundImages(String image,String mode){boolean main=mode.equals("Main background"),schedule=mode.equals("Schedule background");boolean both=mode.equals("Both");nav.setImagePath("");nav.setOpaque(false);top.setImagePath(main?image:"");top.setOpaque(!both);grid.setImagePath(schedule?image:"");page.setImagePath(both?image:"");}
    private void exportSchedule(){JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Export schedule");chooser.setSelectedFile(new java.io.File("MySchedule.json"));chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Task Scheduler JSON (*.json)","json"));if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;Path file=chooser.getSelectedFile().toPath();if(!file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".json"))file=file.resolveSibling(file.getFileName()+".json");Path destination=file;status.setText("Exporting schedule…");new SwingWorker<Void,Void>(){protected Void doInBackground(){service.exportTasks(destination);return null;}protected void done(){try{get();status.setText("Schedule exported.");}catch(Exception ex){status.setText("Could not export schedule.");JOptionPane.showMessageDialog(ScheduleFrame.this,"Could not write the selected schedule file.","Export failed",JOptionPane.ERROR_MESSAGE);}}}.execute();}
    private void importSchedule(){JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Import schedule");chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Task Scheduler JSON (*.json)","json"));if(chooser.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;Path file=chooser.getSelectedFile().toPath();Object[] choices={"Merge", "Replace all", "Cancel"};int choice=JOptionPane.showOptionDialog(this,"Merge adds or updates tasks from the file and keeps other saved tasks. Replace all overwrites the current schedule.","Import schedule",JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,null,choices,choices[0]);if(choice<0||choice==2)return;if(choice==1&&JOptionPane.showConfirmDialog(this,"Replace every task currently saved on this device?","Confirm replace",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;TaskService.ImportMode mode=choice==1?TaskService.ImportMode.REPLACE:TaskService.ImportMode.MERGE;status.setText("Importing schedule…");new SwingWorker<Void,Void>(){protected Void doInBackground(){service.importTasks(file,mode);return null;}protected void done(){try{get();status.setText("Schedule imported.");load();}catch(Exception ex){Throwable cause=ex.getCause();String message=cause instanceof IllegalArgumentException||cause instanceof IllegalStateException?cause.getMessage():"Could not read the selected schedule file.";status.setText("Import failed.");JOptionPane.showMessageDialog(ScheduleFrame.this,message,"Import failed",JOptionPane.ERROR_MESSAGE);}}}.execute();}
    private static LocalTime parseTime(String value){try{return LocalTime.parse(value,DateTimeFormatter.ofPattern("HH:mm"));}catch(RuntimeException ex){return LocalTime.of(8,0);}}
    private Color[] colors(){ThemeStyle.Palette p=ThemeStyle.palette(theme);return new Color[]{p.primary(),p.surface(),p.task(),p.text()};}
    private Color scheduleColor(Color color){return grid.hasImage()||page.hasImage()?new Color(color.getRed(),color.getGreen(),color.getBlue(),190):color;}
    private void applyTheme(){Color[] p=colors();RoundedButtonUI.setTheme(theme);getContentPane().setBackground(p[1]);page.setBackground(p[1]);top.setBackground(p[1]);nav.setBackground(p[1]);grid.setBackground(p[0]);}
    private void load(){
        LocalDate week=monday;heading.setText(week.format(DateTimeFormatter.ofPattern("MMM d"))+" – "+week.plusDays(6).format(DateTimeFormatter.ofPattern("MMM d, yyyy")));status.setText("Loading schedule…");
        new SwingWorker<List<Task>,Void>(){protected List<Task> doInBackground(){return service.forWeek(week);}protected void done(){try{tasks=get();status.setText(" ");render();}catch(Exception ex){status.setText("Could not read the local schedule file.");tasks=List.of();render();}}}.execute();
    }
    void refreshTasks(){load();}
    private void showWeekSummary(){
        LocalDate week=monday;status.setText("Preparing summary…");
        new SwingWorker<com.mycompany.taskscheduler.service.WeekSummary,Void>(){
            protected com.mycompany.taskscheduler.service.WeekSummary doInBackground(){return service.weekSummary(week);}
            protected void done(){try{var summary=get();status.setText(" ");new WeekSummaryDialog(ScheduleFrame.this,summary).setVisible(true);}
                catch(Exception ex){JOptionPane.showMessageDialog(ScheduleFrame.this,"Could not load the weekly summary.","Summary failed",JOptionPane.WARNING_MESSAGE);}}
        }.execute();
    }
    private void exportCalendar(){
        LocalDate week=monday;JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Export week to calendar");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Calendar file (*.ics)","ics"));
        chooser.setSelectedFile(new java.io.File("Schedule-"+week+".ics"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path file=chooser.getSelectedFile().toPath();
        if(!file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".ics"))file=file.resolveSibling(file.getFileName()+".ics");
        if(java.nio.file.Files.exists(file)&&JOptionPane.showConfirmDialog(this,"Replace the existing calendar file?","Confirm export",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        Path destination=file;status.setText("Exporting calendar…");
        new SwingWorker<Void,Void>(){
            protected Void doInBackground(){service.exportCalendar(week,destination);return null;}
            protected void done(){try{get();status.setText("Calendar exported.");}catch(Exception ex){status.setText("Calendar export failed.");JOptionPane.showMessageDialog(ScheduleFrame.this,"Could not write the calendar file.","Export failed",JOptionPane.WARNING_MESSAGE);}}
        }.execute();
    }
    private void render(){
        if(advanced){renderAdvanced();return;}
        selectedDayLabel.setText(" ");
        grid.setLayout(new GridBagLayout());
        Color[] palette=colors();grid.removeAll();GridBagConstraints c=new GridBagConstraints();c.insets=new Insets(0,0,1,1);c.fill=GridBagConstraints.BOTH;c.weightx=1;c.gridx=0;c.gridy=0;c.weighty=0;addCell("Time",palette[1],true,c);
        DateTimeFormatter dayFmt=DateTimeFormatter.ofPattern("EEE  M/d");for(int d=0;d<7;d++){c.gridx=d+1;addCell(monday.plusDays(d).format(dayFmt),palette[1],true,c);}
        List<LocalTime> visibleTimes=new java.util.ArrayList<>();
        for(int row=0;row<rowCount;row++)visibleTimes.add(automatic?firstTime.plusMinutes((long)row*SLOT_MINUTES):manualTime(row));
        for(int row=0;row<visibleTimes.size();row++){
            LocalTime slotTime=visibleTimes.get(row);c.gridy=row+1;c.gridx=0;c.weightx=0;
            addTimeCell(row,manualIndexFor(slotTime),ClockFormat.format(slotTime,twentyFourHour),palette[1],c);
            for(int d=0;d<7;d++){
                LocalDate day=monday.plusDays(d);c.gridx=d+1;c.weightx=1;
                Task current=taskAt(day,slotTime);
                if(current!=null){if(row>0&&current.equals(taskAt(day,visibleTimes.get(row-1))))continue;int span=1;while(row+span<visibleTimes.size()&&current.equals(taskAt(day,visibleTimes.get(row+span))))span++;c.gridy=row+1;c.gridheight=span;c.weighty=0;JPanel block=taskBlock(current,day,slotTime,palette[2]);grid.add(block,c);}
                else {c.gridy=row+1;c.gridheight=1;c.weighty=1;JPanel empty=new JPanel();empty.setOpaque(true);empty.setBackground(scheduleColor(Color.WHITE));empty.setBorder(BorderFactory.createLineBorder(palette[0]));empty.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2)edit(null,day,slotTime);}});grid.add(empty,c);
                }
            }
        }
        grid.revalidate();grid.repaint();
    }
    private void renderAdvanced(){
        Color[] palette=colors();grid.removeAll();grid.setLayout(new javax.swing.BoxLayout(grid,javax.swing.BoxLayout.X_AXIS));
        selectedDayLabel.setText("Rows for: "+monday.plusDays(selectedDayIndex).getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT,java.util.Locale.getDefault()));
        DateTimeFormatter dateFmt=DateTimeFormatter.ofPattern("EEEE M/d");
        for(int d=0;d<7;d++){
            final int dayIndex=d;LocalDate day=monday.plusDays(d);List<LocalTime> times=advancedTimes(d);
            boolean picture=grid.hasImage()||page.hasImage();JPanel dayGrid=new JPanel(new GridBagLayout());dayGrid.setOpaque(!picture);dayGrid.setBackground(scheduleColor(palette[0]));dayGrid.setBorder(BorderFactory.createCompoundBorder(
                    picture?BorderFactory.createLineBorder(d==selectedDayIndex?palette[3]:palette[0]):new RoundedBorder(d==selectedDayIndex?palette[3]:palette[0],20),BorderFactory.createEmptyBorder(1,1,1,1)));
            GridBagConstraints cell=new GridBagConstraints();cell.insets=new Insets(0,0,1,1);cell.fill=GridBagConstraints.BOTH;cell.weightx=0.5;cell.gridy=0;cell.gridx=0;cell.weighty=0;
            addDayCell(dayGrid,"Time",palette[1],true,cell);cell.gridx=1;JLabel dayHeader=new JLabel(day.format(dateFmt),SwingConstants.CENTER);dayHeader.setOpaque(true);dayHeader.setBackground(scheduleColor(palette[1]));dayHeader.setForeground(palette[3]);dayHeader.setBorder(BorderFactory.createLineBorder(palette[0]));dayHeader.setFont(dayHeader.getFont().deriveFont(Font.BOLD));dayHeader.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){selectAdvancedDay(dayIndex);}});dayGrid.add(dayHeader,cell);
            List<AdvancedDisplayRow> displayRows=advancedDisplayRows(day,times);
            for(int r=0;r<displayRows.size();r++){
                AdvancedDisplayRow display=displayRows.get(r);LocalTime slotTime=display.time();Task mergedTask=display.task();cell.gridy=r+1;cell.gridx=0;cell.gridheight=1;cell.weighty=1;
                String timeText=mergedTask==null?ClockFormat.format(slotTime,twentyFourHour):ClockFormat.format(mergedTask.start().toLocalTime(),twentyFourHour)+" to "+ClockFormat.format(mergedTask.end().toLocalTime(),twentyFourHour)+(mergedTask.start().toLocalDate().equals(mergedTask.end().toLocalDate())?"":" ("+mergedTask.end().toLocalDate()+")");
                JLabel timeLabel=new JLabel(timeText,SwingConstants.CENTER);timeLabel.setOpaque(true);timeLabel.setBackground(scheduleColor(palette[1]));timeLabel.setBorder(BorderFactory.createLineBorder(palette[0]));timeLabel.setFont(timeLabel.getFont().deriveFont(Font.BOLD));
                if(mergedTask==null&&!automatic){int rowIndex=times.indexOf(slotTime);timeLabel.setToolTipText("Double-click to edit this day's time row");timeLabel.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2)editAdvancedTime(dayIndex,rowIndex,slotTime);}});}
                dayGrid.add(timeLabel,cell);cell.gridx=1;
                if(mergedTask!=null){dayGrid.add(taskBlock(mergedTask,day,slotTime,palette[2]),cell);}
                else {JPanel empty=new JPanel();empty.setOpaque(true);empty.setBackground(scheduleColor(Color.WHITE));empty.setBorder(BorderFactory.createLineBorder(palette[0]));empty.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2)edit(null,day,slotTime);}});dayGrid.add(empty,cell);}
            }
            dayGrid.setPreferredSize(new Dimension(232,Math.max(420,52+displayRows.size()*70)));dayGrid.setMaximumSize(new Dimension(232,Integer.MAX_VALUE));
            dayGrid.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){selectAdvancedDay(dayIndex);}});
            grid.add(dayGrid);
            if(d<6)grid.add(javax.swing.Box.createHorizontalStrut(grid.hasImage()||page.hasImage()?8:18));
        }
        grid.revalidate();grid.repaint();
    }
    private void addDayCell(JPanel panel,String text,Color bg,boolean bold,GridBagConstraints c){JLabel l=new JLabel(text,SwingConstants.CENTER);l.setOpaque(true);l.setBackground(scheduleColor(bg));l.setForeground(colors()[3]);l.setBorder(BorderFactory.createLineBorder(colors()[0]));if(bold)l.setFont(l.getFont().deriveFont(Font.BOLD));panel.add(l,c);}
    private void selectAdvancedDay(int dayIndex){if(selectedDayIndex!=dayIndex){selectedDayIndex=dayIndex;renderAdvanced();}}
    private List<LocalTime> advancedTimes(int dayIndex){int count=clamp(preferences.getInt("advanced.rowCount."+dayIndex,rowCount),ROW_MIN,ROW_MAX);List<LocalTime> times=new java.util.ArrayList<>();for(int row=0;row<count;row++){String key="advanced.manualTime."+dayIndex+"."+row;times.add(automatic?firstTime.plusMinutes((long)row*SLOT_MINUTES):parseTime(preferences.get(key,firstTime.plusMinutes((long)row*SLOT_MINUTES).format(DateTimeFormatter.ofPattern("HH:mm")))));}return times;}
    private Task taskAt(LocalDate day,LocalTime time){
        var from=day.atTime(time);var until=from.plusMinutes(SLOT_MINUTES);var midnight=day.plusDays(1).atStartOfDay();
        if(until.isAfter(midnight))until=midnight;
        var slotEnd=until;
        return tasks.stream().filter(t->Task.overlaps(from,slotEnd,t.start(),t.end())).findFirst().orElse(null);
    }
    private List<AdvancedDisplayRow> advancedDisplayRows(LocalDate day,List<LocalTime> times){
        List<AdvancedDisplayRow> rows=new java.util.ArrayList<>();
        for(int i=0;i<times.size();i++){
            LocalTime time=times.get(i);
            Task task=taskAt(day,time);
            if(task==null){rows.add(new AdvancedDisplayRow(time,null));continue;}
            rows.add(new AdvancedDisplayRow(time,task));
            while(i+1<times.size()&&task.equals(taskAt(day,times.get(i+1))))i++;
        }
        return rows;
    }
    private void editAdvancedTime(int dayIndex,int row,LocalTime value){String entered=JOptionPane.showInputDialog(this,"Time for this day ("+ClockFormat.example(twentyFourHour)+"):",ClockFormat.format(value,twentyFourHour));if(entered==null)return;try{LocalTime parsed=ClockFormat.parse(entered,twentyFourHour);preferences.put("advanced.manualTime."+dayIndex+"."+row,parsed.format(DateTimeFormatter.ofPattern("HH:mm")));renderAdvanced();}catch(RuntimeException ex){JOptionPane.showMessageDialog(this,"Enter a valid time using "+ClockFormat.example(twentyFourHour)+".","Invalid time",JOptionPane.WARNING_MESSAGE);}}
    private void addCell(String text,Color color,boolean bold,GridBagConstraints c){JLabel l=new JLabel(text,SwingConstants.CENTER);l.setOpaque(true);l.setBackground(scheduleColor(color));l.setBorder(BorderFactory.createLineBorder(colors()[0]));if(bold)l.setFont(l.getFont().deriveFont(Font.BOLD));grid.add(l,c);}
    private int manualIndexFor(LocalTime time){if(automatic)return -1;for(int i=0;i<rowCount;i++)if(manualTime(i).equals(time))return i;return -1;}
    private void addTimeCell(int row,int manualIndex,String display,Color bg,GridBagConstraints c){JLabel label=new JLabel(display,SwingConstants.CENTER);label.setOpaque(true);label.setBackground(scheduleColor(bg));label.setBorder(BorderFactory.createLineBorder(colors()[0]));label.setFont(label.getFont().deriveFont(Font.BOLD));if(manualIndex>=0)label.setToolTipText("Double-click to set this row's time");label.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(manualIndex>=0&&e.getClickCount()==2){String entered=JOptionPane.showInputDialog(ScheduleFrame.this,"Time for row ("+ClockFormat.example(twentyFourHour)+"):",label.getText());if(entered!=null)try{LocalTime parsed=ClockFormat.parse(entered,twentyFourHour);preferences.put("manualTime."+manualIndex,parsed.format(DateTimeFormatter.ofPattern("HH:mm")));render();}catch(RuntimeException ex){JOptionPane.showMessageDialog(ScheduleFrame.this,"Enter a valid time using "+ClockFormat.example(twentyFourHour)+".","Invalid time",JOptionPane.WARNING_MESSAGE);}}}});grid.add(label,c);}
    private JPanel taskBlock(Task task,LocalDate day,LocalTime cellStart,Color taskColor){
        JPanel block=new RoundedPanel(18);block.setLayout(new BorderLayout(2,2));block.setBackground(scheduleColor(taskColor));block.setBorder(new RoundedBorder(colors()[0],18));
        String content;
        if(advanced){if(task.activities().isEmpty())content="<b>"+escape(task.title())+"</b>";else content=task.activities().stream().map(a->"• "+escape(a.title())).collect(java.util.stream.Collectors.joining("<br>"));}
        else content="<b>"+escape(task.title())+"</b><br>"+ClockFormat.format(task.start().toLocalTime(),twentyFourHour)+"–"+ClockFormat.format(task.end().toLocalTime(),twentyFourHour)+(task.start().toLocalDate().equals(task.end().toLocalDate())?"":" ("+task.end().toLocalDate()+")")+(task.notes().isBlank()?"":"<br>"+escape(task.notes()));
        JLabel title=new JLabel("<html>"+content+"</html>");title.setVerticalAlignment(SwingConstants.TOP);title.setBorder(BorderFactory.createEmptyBorder(4,5,4,5));block.add(title,BorderLayout.CENTER);
        if(task.status()!=TaskStatus.PENDING)title.setText("<html><b>"+task.status()+"</b><br>"+content+"</html>");
        block.setToolTipText(advanced?"Double-click to plan activities; right-click for task options":"Click to edit; right-click for task options");
        java.awt.event.MouseAdapter actions=new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(javax.swing.SwingUtilities.isRightMouseButton(e))taskMenu(task,day,cellStart,e);else if(advanced&&e.getClickCount()>=2)openActivityPlan(task);else if(!advanced&&e.getClickCount()>0)edit(task,day,cellStart);}};
        block.addMouseListener(actions);title.addMouseListener(actions);return block;
    }
    private void openActivityPlan(Task task){ActivityPlanDialog dialog=new ActivityPlanDialog(this,task,twentyFourHour);dialog.setVisible(true);List<com.mycompany.taskscheduler.model.TaskActivity> plan=dialog.result();if(plan==null)return;runDb(()->service.saveActivities(task.id(),plan),"Activity plan saved.");}
    private LocalTime manualTime(int row){return parseTime(preferences.get("manualTime."+row,firstTime.plusMinutes((long)row*SLOT_MINUTES).format(DateTimeFormatter.ofPattern("HH:mm"))));}
    private void edit(Task task,LocalDate day,LocalTime time){TaskDialog dialog=new TaskDialog(this,task,day,time,twentyFourHour);dialog.setVisible(true);TaskDialog.Result r=dialog.result();if(r==null)return;runDb(()->{if(r.repeat()!=null)service.createSeries(r.title(),r.notes(),r.start(),r.end(),r.important(),r.repeat(),r.count());else service.save(r.id(),r.title(),r.notes(),r.start(),r.end(),r.important());},"Task saved.");}
    private void taskMenu(Task task,LocalDate day,LocalTime time,java.awt.event.MouseEvent event){
        javax.swing.JPopupMenu menu=new javax.swing.JPopupMenu();
        addMenuItem(menu,"Edit task",()->edit(task,day,time));addMenuItem(menu,"Activity plan",()->openActivityPlan(task));
        menu.addSeparator();
        for(TaskStatus state:TaskStatus.values())if(state!=task.status())addMenuItem(menu,"Mark "+state.name().toLowerCase(java.util.Locale.ROOT),()->runDb(()->service.setStatus(task.id(),state),"Task status updated."));
        menu.addSeparator();addMenuItem(menu,"Delete task",()->delete(task));
        if(task.seriesId()!=null)addMenuItem(menu,"Delete entire series",()->{if(JOptionPane.showConfirmDialog(this,"Delete every occurrence in this series?","Delete series",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)deleteTasks(List.of(task.id()),true);});
        menu.show(event.getComponent(),event.getX(),event.getY());
    }
    private void addMenuItem(javax.swing.JPopupMenu menu,String label,Runnable action){javax.swing.JMenuItem item=new javax.swing.JMenuItem(label);item.addActionListener(e->action.run());menu.add(item);}
    private void openSearch(){
        status.setText("Loading tasks…");new SwingWorker<List<Task>,Void>(){
            protected List<Task> doInBackground(){return service.search("",null,false);}
            protected void done(){try{TaskSearchDialog dialog=new TaskSearchDialog(ScheduleFrame.this,get());status.setText(" ");dialog.setVisible(true);Task task=dialog.selected();if(task!=null){monday=task.start().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));selectedDayIndex=task.start().getDayOfWeek().getValue()-1;load();edit(task,task.start().toLocalDate(),task.start().toLocalTime());}}catch(Exception ex){status.setText("Could not load tasks.");}}
        }.execute();
    }
    private void openClearDialog(){status.setText("Loading tasks…");new SwingWorker<List<Task>,Void>(){protected List<Task> doInBackground(){return service.allTasks();}protected void done(){try{status.setText(" ");ClearTasksDialog dialog=new ClearTasksDialog(ScheduleFrame.this,get(),twentyFourHour);dialog.setVisible(true);List<org.bson.types.ObjectId> selected=dialog.selectedIds();if(selected.isEmpty())return;if(JOptionPane.showConfirmDialog(ScheduleFrame.this,"Delete "+selected.size()+" selected task(s)?","Confirm clear",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;deleteTasks(selected,false);}catch(Exception ex){status.setText("Could not load tasks for clearing.");JOptionPane.showMessageDialog(ScheduleFrame.this,"Could not read the local schedule file.","Clear unavailable",JOptionPane.ERROR_MESSAGE);}}}.execute();}
    private void delete(Task task){if(JOptionPane.showConfirmDialog(this,"Delete “"+task.title()+"”?","Delete task",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;deleteTasks(List.of(task.id()),false);}
    private void deleteTasks(List<org.bson.types.ObjectId> ids,boolean series){
        status.setText("Deleting…");new SwingWorker<List<Task>,Void>(){
            protected List<Task> doInBackground(){return service.deleteWithSnapshot(ids,series);}
            protected void done(){try{List<Task> removed=get();if(!removed.isEmpty())undoDeletes.push(removed);status.setText("Task(s) deleted.");load();}catch(Exception ex){JOptionPane.showMessageDialog(ScheduleFrame.this,"Could not delete tasks.","Delete failed",JOptionPane.WARNING_MESSAGE);}}
        }.execute();
    }
    private void undoDelete(){
        if(undoDeletes.isEmpty()){status.setText("No deletions to undo in this session.");return;}
        List<Task> removed=undoDeletes.peek();
        runDb(()->service.restore(removed),"Deletion undone.",()->undoDeletes.removeFirstOccurrence(removed));
    }
    private void runDb(Runnable operation,String success){runDb(operation,success,()->{});}
    private void runDb(Runnable operation,String success,Runnable after){status.setText("Saving…");new SwingWorker<Void,Void>(){protected Void doInBackground(){operation.run();return null;}protected void done(){try{get();after.run();status.setText(success);load();}catch(Exception e){Throwable cause=e.getCause();String m=cause instanceof IllegalArgumentException||cause instanceof IllegalStateException?cause.getMessage():"Could not save the local schedule file.";JOptionPane.showMessageDialog(ScheduleFrame.this,m,"Task not saved",JOptionPane.WARNING_MESSAGE);status.setText(" ");}}}.execute();}
    private static String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\n","<br>");}
}
