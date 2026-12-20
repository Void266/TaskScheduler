package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.service.WeekSummary;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class WeekSummaryDialog extends JDialog {
    WeekSummaryDialog(java.awt.Frame owner,WeekSummary summary){
        super(owner,"Weekly summary",true);
        String range=summary.monday().format(DateTimeFormatter.ISO_LOCAL_DATE)+" – "+summary.monday().plusDays(6);
        JPanel overview=new JPanel();overview.setLayout(new BoxLayout(overview,BoxLayout.Y_AXIS));
        overview.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));
        overview.add(new JLabel("Week: "+range));
        overview.add(new JLabel("Tasks: "+summary.tasks()+"   ·   Important: "+summary.important()));
        overview.add(new JLabel("Completed: "+summary.completed()+"   ·   Pending: "+summary.pending()+"   ·   Skipped: "+summary.skipped()));
        overview.add(new JLabel("Planned time: "+duration(summary.plannedMinutes())+"   ·   Completed time: "+duration(summary.completedMinutes())));
        DefaultTableModel model=new DefaultTableModel(new String[]{"Day","Planned","Completed"},0){public boolean isCellEditable(int row,int column){return false;}};
        for(var day:summary.days())model.addRow(new Object[]{day.date().format(DateTimeFormatter.ofPattern("EEE, MMM d")),duration(day.plannedMinutes()),duration(day.completedMinutes())});
        JTable table=new JTable(model);table.setRowHeight(24);
        JButton close=new JButton("Close");close.addActionListener(e->dispose());JPanel buttons=new JPanel();buttons.add(close);
        add(overview,BorderLayout.NORTH);add(new JScrollPane(table),BorderLayout.CENTER);add(buttons,BorderLayout.SOUTH);
        setPreferredSize(new Dimension(460,340));ThemeStyle.apply(this,ThemeStyle.currentName());DialogTitleBar.install(this);pack();setLocationRelativeTo(owner);
    }
    private static String duration(long minutes){return minutes/60+"h "+minutes%60+"m";}
}
