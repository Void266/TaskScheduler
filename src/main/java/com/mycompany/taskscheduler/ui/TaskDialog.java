package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.service.TaskService.Repeat;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import org.bson.types.ObjectId;

final class TaskDialog extends JDialog {
    record Result(ObjectId id,String title,String notes,LocalDateTime start,LocalDateTime end,boolean important,Repeat repeat,int count){}
    private static final DateTimeFormatter DATE=DateTimeFormatter.ISO_LOCAL_DATE;
    private final boolean twentyFourHour;
    private final JTextArea title=new JTextArea(2,24);
    private final JTextField date=new JTextField(10),endDate=new JTextField(10),start=new JTextField(5),end=new JTextField(5);
    private final JTextArea notes=new JTextArea(3,24);
    private final JCheckBox important=new JCheckBox("Keep this task when clearing unimportant tasks");
    private final JCheckBox recurring=new JCheckBox("Repeat");
    private final javax.swing.JComboBox<Repeat> interval=new javax.swing.JComboBox<>(Repeat.values());
    private final javax.swing.JSpinner count=new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(4,2,52,1));
    private final JLabel titleCount=new JLabel(),notesCount=new JLabel();
    private Result result;
    TaskDialog(java.awt.Frame owner,Task task,LocalDate initialDate,LocalTime initialTime,boolean twentyFourHour){
        super(owner,task==null?"Add task":"Edit task",true);
        this.twentyFourHour=twentyFourHour;
        LogoAssets.applyWindowIcon(this);
        JPanel fields=new JPanel(new GridBagLayout());
        title.setLineWrap(true);title.setWrapStyleWord(true);
        addField(fields,0,"Title",counterPanel(title,titleCount,100));
        addField(fields,1,"Start date (YYYY-MM-DD)",date);
        String timeLabel=" ("+ClockFormat.example(twentyFourHour)+")";
        addField(fields,2,"Start"+timeLabel,start);
        addField(fields,3,"End date (YYYY-MM-DD)",endDate);
        addField(fields,4,"End"+timeLabel,end);
        date.setBorder(new RoundedBorder());endDate.setBorder(new RoundedBorder());start.setBorder(new RoundedBorder());end.setBorder(new RoundedBorder());
        addField(fields,5,"Importance",important);
        notes.setLineWrap(true);notes.setWrapStyleWord(true);
        addField(fields,6,"Notes",counterPanel(notes,notesCount,500));
        if(task==null){
            JPanel repeatFields=new JPanel();repeatFields.add(recurring);repeatFields.add(interval);repeatFields.add(new JLabel("Occurrences"));repeatFields.add(count);
            interval.setEnabled(false);count.setEnabled(false);
            recurring.addActionListener(e->{interval.setEnabled(recurring.isSelected());count.setEnabled(recurring.isSelected());});
            addField(fields,7,"Recurrence",repeatFields);
        }
        JPanel buttons=new JPanel();JButton save=new JButton("Save"),cancel=new JButton("Cancel");buttons.add(save);buttons.add(cancel);
        add(fields,BorderLayout.CENTER);add(buttons,BorderLayout.SOUTH);getRootPane().setBorder(javax.swing.BorderFactory.createEmptyBorder(12,12,12,12));
        if(task==null){date.setText(initialDate.format(DATE));endDate.setText(initialDate.atTime(initialTime).plusHours(1).toLocalDate().format(DATE));start.setText(ClockFormat.format(initialTime,twentyFourHour));end.setText(ClockFormat.format(initialTime.plusMinutes(60),twentyFourHour));}
        else{title.setText(task.title());notes.setText(task.notes());date.setText(task.start().toLocalDate().format(DATE));endDate.setText(task.end().toLocalDate().format(DATE));start.setText(ClockFormat.format(task.start().toLocalTime(),twentyFourHour));end.setText(ClockFormat.format(task.end().toLocalTime(),twentyFourHour));important.setSelected(task.important());}
        date.addFocusListener(new java.awt.event.FocusAdapter(){
            private String previous;
            public void focusGained(java.awt.event.FocusEvent e){previous=date.getText().strip();}
            public void focusLost(java.awt.event.FocusEvent e){if(endDate.getText().strip().equals(previous))try{endDate.setText(LocalDate.parse(date.getText().strip(),DATE).format(DATE));}catch(RuntimeException ignored){}}
        });
        save.addActionListener(e->submit(task==null?null:task.id()));cancel.addActionListener(e->dispose());getRootPane().setDefaultButton(save);ThemeStyle.apply(this,ThemeStyle.currentName());DialogTitleBar.install(this);pack();
        java.awt.GraphicsConfiguration screen=owner==null?getGraphicsConfiguration():owner.getGraphicsConfiguration();
        if(screen==null)setLocationRelativeTo(null);else{java.awt.Rectangle bounds=screen.getBounds();java.awt.Insets insets=java.awt.Toolkit.getDefaultToolkit().getScreenInsets(screen);setLocation(bounds.x+insets.left+(bounds.width-insets.left-insets.right-getWidth())/2,bounds.y+insets.top+(bounds.height-insets.top-insets.bottom-getHeight())/2);}
    }
    private void addField(JPanel panel,int row,String label,java.awt.Component field){
        GridBagConstraints c=new GridBagConstraints();c.gridy=row;c.gridx=0;c.anchor=GridBagConstraints.LINE_START;c.insets=new Insets(4,2,4,12);
        panel.add(new JLabel(label),c);c.gridx=1;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(4,2,4,2);panel.add(field,c);
    }
    private JPanel counterPanel(JTextArea area,JLabel count,int limit){JPanel panel=new JPanel(new BorderLayout(2,3));area.setBorder(javax.swing.BorderFactory.createEmptyBorder(6,8,6,8));javax.swing.JScrollPane scroll=new javax.swing.JScrollPane(area);scroll.setBorder(new RoundedBorder());panel.add(scroll,BorderLayout.CENTER);count.setHorizontalAlignment(SwingConstants.RIGHT);panel.add(count,BorderLayout.SOUTH);area.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){update();}public void removeUpdate(DocumentEvent e){update();}public void changedUpdate(DocumentEvent e){update();}private void update(){count.setText(area.getText().length()+" / "+limit+" characters");count.setForeground(area.getText().length()>limit?java.awt.Color.RED:java.awt.Color.DARK_GRAY);}});return panel;}
    private void submit(ObjectId id){
        try{LocalDate d=LocalDate.parse(date.getText().strip(),DATE);LocalTime s=ClockFormat.parse(start.getText(),twentyFourHour),e=ClockFormat.parse(end.getText(),twentyFourHour);
            LocalDate last=LocalDate.parse(endDate.getText().strip(),DATE);
            if(!last.atTime(e).isAfter(d.atTime(s)))throw new IllegalArgumentException("End must follow start.");
            result=new Result(id,title.getText(),notes.getText(),d.atTime(s),last.atTime(e),important.isSelected(),recurring.isSelected()?(Repeat)interval.getSelectedItem():null,(Integer)count.getValue());dispose();
        }catch(RuntimeException ex){JOptionPane.showMessageDialog(this,"Enter valid dates (YYYY-MM-DD) and times using "+ClockFormat.example(twentyFourHour)+". The end must follow the start.","Check task details",JOptionPane.WARNING_MESSAGE);}
    }
    Result result(){return result;}
}
