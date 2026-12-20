package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.model.Task;
import com.mycompany.taskscheduler.model.TaskStatus;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Filters a snapshot of the schedule so typing never blocks on file reads. */
final class TaskSearchDialog extends JDialog {
    private final List<Task> tasks;
    private final JTextField query=new JTextField(22);
    private final JComboBox<String> status=new JComboBox<>(new String[]{"All statuses","PENDING","COMPLETED","SKIPPED"});
    private final JCheckBox important=new JCheckBox("Important only");
    private final DefaultListModel<Task> results=new DefaultListModel<>();
    private final JList<Task> list=new JList<>(results);
    private Task selected;

    TaskSearchDialog(java.awt.Frame owner,List<Task> tasks){
        super(owner,"Search tasks",true);this.tasks=tasks;
        JPanel filters=new JPanel();filters.add(new JLabel("Title or notes"));filters.add(query);filters.add(status);filters.add(important);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer((component,task,index,isSelected,focus)->{
            JLabel label=new JLabel(task.start().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))+"  ·  "+task.title()+"  ·  "+task.status());
            label.setOpaque(true);label.setBorder(BorderFactory.createEmptyBorder(6,8,6,8));
            label.setBackground(isSelected?component.getSelectionBackground():component.getBackground());
            label.setForeground(isSelected?component.getSelectionForeground():component.getForeground());return label;
        });
        JButton open=new JButton("Open task"),cancel=new JButton("Close");
        open.addActionListener(e->{selected=list.getSelectedValue();if(selected!=null)dispose();});cancel.addActionListener(e->dispose());
        list.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2&&list.getSelectedValue()!=null){selected=list.getSelectedValue();dispose();}}});
        JPanel buttons=new JPanel();buttons.add(open);buttons.add(cancel);
        add(filters,BorderLayout.NORTH);add(new JScrollPane(list),BorderLayout.CENTER);add(buttons,BorderLayout.SOUTH);
        query.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){refresh();}public void removeUpdate(DocumentEvent e){refresh();}public void changedUpdate(DocumentEvent e){refresh();}});
        status.addActionListener(e->refresh());important.addActionListener(e->refresh());refresh();
        setPreferredSize(new Dimension(720,420));ThemeStyle.apply(this,ThemeStyle.currentName());DialogTitleBar.install(this);pack();setLocationRelativeTo(owner);
    }
    private void refresh(){
        String term=query.getText().strip().toLowerCase(Locale.ROOT), chosen=(String)status.getSelectedItem();results.clear();
        for(Task task:tasks)if((!important.isSelected()||task.important())&&("All statuses".equals(chosen)||task.status().name().equals(chosen))
                &&(task.title().toLowerCase(Locale.ROOT).contains(term)||task.notes().toLowerCase(Locale.ROOT).contains(term)))results.addElement(task);
        if(!results.isEmpty())list.setSelectedIndex(0);
    }
    Task selected(){return selected;}
}
