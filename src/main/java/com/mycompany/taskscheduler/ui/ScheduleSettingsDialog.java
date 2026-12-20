package com.mycompany.taskscheduler.ui;

import java.awt.*;
import java.io.File;
import java.time.LocalTime;
import javax.swing.*;

final class ScheduleSettingsDialog extends JDialog {
    record Settings(boolean automatic, LocalTime firstTime, String theme, boolean advanced,
            boolean twentyFourHour, String backgroundImage, String backgroundMode, String action) {}

    private final JToggleButton automatic=new JToggleButton(), advanced=new JToggleButton();
    private final JToggleButton reminders=new JToggleButton(), sound=new JToggleButton(),
            desktop=new JToggleButton(), timer=new JToggleButton(), tray=new JToggleButton();
    private final JToggleButton upcoming=new JToggleButton(), startAlarm=new JToggleButton(), endAlarm=new JToggleButton();
    private final JTextField first=new JTextField(10);
    private final JLabel firstLabel=new JLabel(), imagePath=new JLabel(), alarmLabel=new JLabel();
    private final JComboBox<String> clockFormat=new JComboBox<>(new String[]{"12-hour (AM/PM)","24-hour"});
    private final JComboBox<String> theme=new JComboBox<>(new String[]{"Rose","Ocean","Forest","Lavender","Sunset","Slate"});
    private final JComboBox<String> imageMode=new JComboBox<>(new String[]{"Main background","Schedule background","Both"});
    private final JComboBox<Integer> reminderMinutes=new JComboBox<>(new Integer[]{0,5,10,15,30,60});
    private String backgroundImage, alarmPath=TaskReminders.PREFS.get("reminderAudio","");
    private Settings result;

    ScheduleSettingsDialog(Frame owner, boolean auto, LocalTime time, String themeName,
            boolean advancedMode, boolean twentyFourHour, String currentImage, String currentMode) {
        super(owner,"Schedule Settings",true);
        LogoAssets.applyWindowIcon(this);
        backgroundImage=currentImage;
        automatic.setSelected(auto);advanced.setSelected(advancedMode);
        clockFormat.setSelectedIndex(twentyFourHour?1:0);first.setText(ClockFormat.format(time,twentyFourHour));
        first.setEnabled(auto);updateFirstLabel();theme.setSelectedItem(themeName);imageMode.setSelectedItem(currentMode);
        setFileLabel(imagePath,currentImage,"No picture selected");updateAlarmLabel();
        var prefs=TaskReminders.PREFS;
        reminders.setSelected(prefs.getBoolean("remindersEnabled",true));
        sound.setSelected(prefs.getBoolean("reminderSound",true));
        desktop.setSelected(prefs.getBoolean("reminderDesktop",true));
        timer.setSelected(prefs.getBoolean("reminderTimer",true));
        tray.setSelected(prefs.getBoolean("reminderTray",true));tray.setEnabled(SystemTray.isSupported());
        upcoming.setSelected(prefs.getBoolean("alarmUpcoming",true));
        startAlarm.setSelected(prefs.getBoolean("alarmStart",true));endAlarm.setSelected(prefs.getBoolean("alarmEnd",true));
        reminderMinutes.setSelectedItem(prefs.getInt("reminderMinutes",5));
        updateToggleLabels();
        for(JToggleButton button:new JToggleButton[]{automatic,advanced,reminders,sound,desktop,timer,tray,upcoming,startAlarm,endAlarm})
            button.addActionListener(e->{first.setEnabled(automatic.isSelected());updateToggleLabels();});
        clockFormat.addActionListener(e->changeClockFormat(time));

        JPanel general=form(), appearance=form(), alerts=form();
        row(general,0,"Time mode",automatic);row(general,1,firstLabel,first);
        row(general,2,"Clock format",clockFormat);row(general,3,"Advanced mode",advanced);
        row(appearance,0,"Color theme",theme);
        JButton chooseImage=new JButton("Choose…"),clearImage=new JButton("Clear");
        row(appearance,1,"Picture",group(chooseImage,clearImage));row(appearance,2,"File",imagePath);
        row(appearance,3,"Apply picture to",imageMode);
        chooseImage.addActionListener(e->{JFileChooser chooser=new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images (PNG, JPG, GIF)","png","jpg","jpeg","gif"));
            if(chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION){backgroundImage=chooser.getSelectedFile().getAbsolutePath();setFileLabel(imagePath,backgroundImage,"No picture selected");}});
        clearImage.addActionListener(e->{backgroundImage="";setFileLabel(imagePath,"","No picture selected");});
        JPanel reminderOptions=new JPanel(new GridLayout(0,2,5,4));
        for(JToggleButton button:new JToggleButton[]{reminders,sound,desktop,timer})reminderOptions.add(button);
        row(alerts,0,"Reminders",reminderOptions);
        row(alerts,1,"Minutes before start",reminderMinutes);
        row(alerts,2,"Alarm types",group(upcoming,startAlarm,endAlarm));
        row(alerts,3,"Background",tray);
        JButton chooseAudio=new JButton("Choose…"),preview=new JButton("Preview"),stop=new JButton("Stop"),reset=new JButton("Default");
        row(alerts,5,"Alarm sound",group(chooseAudio,preview,stop,reset));row(alerts,6,"Audio file",alarmLabel);
        chooseAudio.addActionListener(e->{JFileChooser chooser=new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Audio and video (WAV, MP4)","wav","mp4"));
            if(chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION){alarmPath=chooser.getSelectedFile().getAbsolutePath();updateAlarmLabel();}});
        preview.addActionListener(e->{if(alarmPath.isBlank())TaskReminders.playBuiltInAlarm(ReminderPlanner.Kind.START);else TaskReminders.playAlarm(alarmPath);});
        stop.addActionListener(e->TaskReminders.stopAlarm());reset.addActionListener(e->{alarmPath="";updateAlarmLabel();});

        JTabbedPane tabs=new JTabbedPane();
        tabs.addTab("General",scroll(general));tabs.addTab("Appearance",scroll(appearance));tabs.addTab("Reminders",scroll(alerts));
        Dimension screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
        tabs.setPreferredSize(new Dimension(Math.min(570,Math.max(320,screen.width-60)),Math.min(335,Math.max(160,screen.height-150))));
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,4));
        JButton importButton=new JButton("Import…"),exportButton=new JButton("Export…"),save=new JButton("Save"),cancel=new JButton("Cancel");
        buttons.add(importButton);buttons.add(exportButton);buttons.add(save);buttons.add(cancel);
        importButton.addActionListener(e->finish("import"));exportButton.addActionListener(e->finish("export"));
        save.addActionListener(e->finish("save"));cancel.addActionListener(e->dispose());
        setLayout(new BorderLayout(6,6));add(tabs,BorderLayout.CENTER);add(buttons,BorderLayout.SOUTH);
        getRootPane().setBorder(BorderFactory.createEmptyBorder(8,10,6,10));
        ThemeStyle.apply(this,ThemeStyle.currentName());DialogTitleBar.install(this);pack();
        setLocationRelativeTo(owner);
    }
    private static JPanel form(){JPanel panel=new JPanel(new GridBagLayout());panel.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));return panel;}
    private static JScrollPane scroll(JPanel panel){return new JScrollPane(panel,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);}
    private static JPanel group(Component... components){JPanel panel=new JPanel(new FlowLayout(FlowLayout.LEFT,5,2));for(Component c:components)panel.add(c);return panel;}
    private static void row(JPanel panel,int index,String label,Component field){row(panel,index,new JLabel(label),field);}
    private static void row(JPanel panel,int index,JLabel label,Component field){
        GridBagConstraints c=new GridBagConstraints();c.gridy=index;c.gridx=0;c.anchor=GridBagConstraints.WEST;
        c.insets=new Insets(4,4,4,12);panel.add(label,c);
        c.gridx=1;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(4,0,4,4);panel.add(field,c);
        if(index==0){GridBagConstraints filler=new GridBagConstraints();filler.gridx=0;filler.gridy=100;filler.weighty=1;panel.add(Box.createVerticalGlue(),filler);}
    }
    private static void setFileLabel(JLabel label,String path,String fallback){
        String name=path==null||path.isBlank()?fallback:new File(path).getName();
        label.setText(name.length()>32?name.substring(0,29)+"…":name);label.setToolTipText(path);
    }
    private void updateAlarmLabel(){setFileLabel(alarmLabel,alarmPath,"Built-in tones");}
    private void updateToggleLabels(){
        automatic.setText("Automatic: "+on(automatic));advanced.setText("Advanced: "+on(advanced));
        reminders.setText("Reminders: "+on(reminders));sound.setText("Sound: "+on(sound));desktop.setText("Notifications: "+on(desktop));
        timer.setText("Timer: "+on(timer));tray.setText("Run in background: "+on(tray));
        upcoming.setText("Upcoming: "+on(upcoming));startAlarm.setText("Start: "+on(startAlarm));endAlarm.setText("End: "+on(endAlarm));
    }
    private static String on(JToggleButton button){return button.isSelected()?"ON":"OFF";}
    private void updateFirstLabel(){firstLabel.setText("First time ("+ClockFormat.example(clockFormat.getSelectedIndex()==1)+")");}
    private void changeClockFormat(LocalTime fallback){
        boolean use24=clockFormat.getSelectedIndex()==1;LocalTime value;
        try{value=ClockFormat.parse(first.getText(),!use24);}catch(RuntimeException ex){value=fallback;}
        first.setText(ClockFormat.format(value,use24));updateFirstLabel();
    }
    private void finish(String action){
        try{
            boolean use24=clockFormat.getSelectedIndex()==1;LocalTime time=ClockFormat.parse(first.getText(),use24);
            var prefs=TaskReminders.PREFS;
            prefs.put("reminderAudio",alarmPath);prefs.putBoolean("remindersEnabled",reminders.isSelected());
            prefs.putBoolean("alarmUpcoming",upcoming.isSelected());prefs.putBoolean("alarmStart",startAlarm.isSelected());prefs.putBoolean("alarmEnd",endAlarm.isSelected());
            prefs.putBoolean("reminderSound",sound.isSelected());prefs.putBoolean("reminderTimer",timer.isSelected());
            prefs.putBoolean("reminderDesktop",desktop.isSelected());prefs.putBoolean("reminderTray",tray.isSelected());
            prefs.putInt("reminderMinutes",(Integer)reminderMinutes.getSelectedItem());
            result=new Settings(automatic.isSelected(),time,(String)theme.getSelectedItem(),advanced.isSelected(),use24,backgroundImage,(String)imageMode.getSelectedItem(),action);
            dispose();
        }catch(RuntimeException ex){JOptionPane.showMessageDialog(this,"Enter a valid time using "+ClockFormat.example(clockFormat.getSelectedIndex()==1)+".","Invalid start time",JOptionPane.WARNING_MESSAGE);}
    }
    Settings result(){return result;}
}
