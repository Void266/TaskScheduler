package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskActivity;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;

final class ActivityPlanDialog extends JDialog {
    private final Task task;
    private final boolean twentyFourHour;
    private final List<TaskActivity> activities;
    private final ActivityTableModel model;
    private final JTextField activityName=new JTextField(18);
    private final JSpinner duration=new JSpinner(new SpinnerNumberModel(1,1,1440,1));
    private final JLabel summary=new JLabel(" ",SwingConstants.RIGHT);
    private final JButton addActivityButton=new JButton("Add activity");
    private List<TaskActivity> result;
    ActivityPlanDialog(java.awt.Frame owner,Task task,boolean twentyFourHour){
        super(owner,"Plan activities: "+task.title(),true);LogoAssets.applyWindowIcon(this);this.task=task;this.twentyFourHour=twentyFourHour;activities=new ArrayList<>(task.activities());model=new ActivityTableModel();setLayout(new BorderLayout(8,8));
        activityName.setBorder(new RoundedBorder());duration.setBorder(new RoundedBorder());
        JLabel range=new JLabel("Time block: "+task.start().toLocalDate()+" "+ClockFormat.format(task.start().toLocalTime(),twentyFourHour)+" to "+ClockFormat.format(task.end().toLocalTime(),twentyFourHour));
        add(range,BorderLayout.NORTH);
        JTable table=new JTable(model);table.setFillsViewportHeight(true);table.setRowHeight(28);table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);table.setPreferredScrollableViewportSize(new java.awt.Dimension(620,260));JScrollPane tableScroll=new JScrollPane(table);tableScroll.setBorder(new RoundedBorder());add(tableScroll,BorderLayout.CENTER);
        JPanel input=new JPanel(new FlowLayout(FlowLayout.LEFT));input.add(new JLabel("Activity"));input.add(activityName);input.add(new JLabel("Duration (minutes)"));input.add(duration);input.add(addActivityButton);
        JPanel order=new JPanel(new FlowLayout(FlowLayout.LEFT));JButton up=new JButton("Move up"),down=new JButton("Move down"),remove=new JButton("Remove");order.add(up);order.add(down);order.add(remove);
        JPanel controls=new JPanel(new BorderLayout());JPanel left=new JPanel(new BorderLayout());left.add(input,BorderLayout.NORTH);left.add(order,BorderLayout.CENTER);controls.add(left,BorderLayout.CENTER);controls.add(summary,BorderLayout.SOUTH);
        JPanel finish=new JPanel(new FlowLayout(FlowLayout.RIGHT));JButton save=new JButton("Save plan"),cancel=new JButton("Cancel");finish.add(save);finish.add(cancel);controls.add(finish,BorderLayout.EAST);add(controls,BorderLayout.SOUTH);
        addActivityButton.addActionListener(e->addActivity(table));remove.addActionListener(e->{int row=table.getSelectedRow();if(row>=0){activities.remove(row);model.fireTableDataChanged();updateSummary();}});
        up.addActionListener(e->move(table,-1));down.addActionListener(e->move(table,1));
        save.addActionListener(e->{result=List.copyOf(activities);dispose();});cancel.addActionListener(e->dispose());
        getRootPane().setBorder(javax.swing.BorderFactory.createEmptyBorder(10,10,10,10));updateSummary();ThemeStyle.apply(this,ThemeStyle.currentName());DialogTitleBar.install(this);pack();setMinimumSize(new java.awt.Dimension(700,440));setLocationRelativeTo(owner);
    }
    private void addActivity(JTable table){
        String title=activityName.getText().strip();int minutes=(Integer)duration.getValue();long used=activities.stream().mapToLong(TaskActivity::durationMinutes).sum();long available=Duration.between(task.start(),task.end()).toMinutes();
        if(title.isEmpty()||title.length()>100){JOptionPane.showMessageDialog(this,"Enter an activity name of 1–100 characters.","Check activity",JOptionPane.WARNING_MESSAGE);return;}
        if(used+minutes>available){JOptionPane.showMessageDialog(this,"That duration exceeds the time remaining in this task block.","Not enough time",JOptionPane.WARNING_MESSAGE);return;}
        activities.add(new TaskActivity(title,minutes));model.fireTableDataChanged();table.setRowSelectionInterval(activities.size()-1,activities.size()-1);activityName.setText("");updateSummary();activityName.requestFocusInWindow();
    }
    private void move(JTable table,int direction){int row=table.getSelectedRow(),other=row+direction;if(row<0||other<0||other>=activities.size())return;TaskActivity activity=activities.remove(row);activities.add(other,activity);model.fireTableDataChanged();table.setRowSelectionInterval(other,other);}
    private int remainingMinutes(){long available=Duration.between(task.start(),task.end()).toMinutes(),used=activities.stream().mapToLong(TaskActivity::durationMinutes).sum();return (int)Math.max(0,Math.min(1440,available-used));}
    private void updateSummary(){long available=Duration.between(task.start(),task.end()).toMinutes(),used=activities.stream().mapToLong(TaskActivity::durationMinutes).sum();int remaining=remainingMinutes();summary.setText(used+" of "+available+" minutes planned  ·  "+remaining+" minutes remaining");addActivityButton.setEnabled(remaining>0);duration.setValue(Math.max(1,remaining));}
    List<TaskActivity> result(){return result;}
    private final class ActivityTableModel extends AbstractTableModel {
        private final String[] columns={"Time", "Activity", "Duration"};
        public int getRowCount(){return activities.size();}public int getColumnCount(){return columns.length;}public String getColumnName(int c){return columns[c];}
        public Object getValueAt(int row,int column){TaskActivity item=activities.get(row);LocalDateTime start=task.start().plusMinutes(activities.subList(0,row).stream().mapToLong(TaskActivity::durationMinutes).sum());LocalDateTime end=start.plusMinutes(item.durationMinutes());return switch(column){case 0->ClockFormat.format(start.toLocalTime(),twentyFourHour)+"–"+ClockFormat.format(end.toLocalTime(),twentyFourHour);case 1->item.title();case 2->item.durationMinutes()+" min";default->"";};}
    }
}
