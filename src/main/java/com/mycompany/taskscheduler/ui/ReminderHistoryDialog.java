package com.mycompany.taskscheduler.ui;

import java.awt.*;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class ReminderHistoryDialog {
    private ReminderHistoryDialog() {}
    static void show(Component owner) {
        var entries=new ReminderHistory(TaskReminders.PREFS.node("reminderHistory")).entries();
        Window window=owner instanceof Window w?w:SwingUtilities.getWindowAncestor(owner);
        JDialog dialog=new JDialog(window,"Reminder History",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        LogoAssets.applyWindowIcon(dialog);
        JPanel panel=new JPanel(new BorderLayout(8,8));
        panel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        panel.add(new JLabel("Recent task reminders and missed events"),BorderLayout.NORTH);
        boolean use24=TaskReminders.PREFS.getBoolean("twentyFourHour",false);
        DateTimeFormatter format=DateTimeFormatter.ofPattern(use24?"MMM d, HH:mm":"MMM d, h:mm a");
        DefaultTableModel model=new DefaultTableModel(new String[]{"Time","Type","Task","Status"},0){
            @Override public boolean isCellEditable(int row,int column){return false;}
        };
        for(var entry:entries){
            String description=entry.description();int divider=description.indexOf(" · ");
            String type=divider<0?description:description.substring(0,divider);
            String title=divider<0?"":description.substring(divider+3);
            model.addRow(new Object[]{entry.time().format(format),type,title,entry.missed()?"Missed":"Delivered"});
        }
        if(entries.isEmpty()){
            JLabel empty=new JLabel("No reminders recorded yet.",SwingConstants.CENTER);
            empty.setPreferredSize(new Dimension(540,240));panel.add(empty,BorderLayout.CENTER);
        }else{
            JTable table=new JTable(model);table.setRowHeight(28);table.setFillsViewportHeight(true);
            table.setPreferredScrollableViewportSize(new Dimension(540,240));
            table.getColumnModel().getColumn(0).setPreferredWidth(130);
            table.getColumnModel().getColumn(2).setPreferredWidth(200);
            panel.add(new JScrollPane(table),BorderLayout.CENTER);
        }
        JButton close=new JButton("Close");close.addActionListener(e->dialog.dispose());
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.add(close);panel.add(actions,BorderLayout.SOUTH);
        dialog.setContentPane(panel);dialog.getRootPane().setDefaultButton(close);
        ThemeStyle.apply(dialog,ThemeStyle.currentName());DialogTitleBar.install(dialog);
        dialog.pack();dialog.setLocationRelativeTo(owner);dialog.setVisible(true);
    }
}
