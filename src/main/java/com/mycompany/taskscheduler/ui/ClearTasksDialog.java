package com.mycompany.taskscheduler.ui;

import com.mycompany.taskscheduler.model.Task;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import org.bson.types.ObjectId;

final class ClearTasksDialog extends JDialog {
    private final TaskTableModel model;
    private List<ObjectId> selected=List.of();
    ClearTasksDialog(java.awt.Frame owner,List<Task> tasks,boolean twentyFourHour){
        super(owner,"Clear Tasks",true);LogoAssets.applyWindowIcon(this);model=new TaskTableModel(tasks,twentyFourHour);setLayout(new BorderLayout(8,8));
        add(new JLabel("Unimportant tasks are selected by default. Review the list before clearing."),BorderLayout.NORTH);
        JTable table=new JTable(model);table.setFillsViewportHeight(true);table.setRowHeight(26);table.setPreferredScrollableViewportSize(new Dimension(720,320));
        if(tasks.isEmpty())add(new JLabel("There are no saved tasks to clear.",JLabel.CENTER),BorderLayout.CENTER);else{JScrollPane tableScroll=new JScrollPane(table);tableScroll.setBorder(new RoundedBorder());add(tableScroll,BorderLayout.CENTER);}
        JButton unimportant=new JButton("Select unimportant"),all=new JButton("Select all"),none=new JButton("Select none"),clear=new JButton("Clear selected"),cancel=new JButton("Cancel");
        unimportant.addActionListener(e->model.selectUnimportant());all.addActionListener(e->model.selectAll());none.addActionListener(e->model.selectNone());
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT));actions.add(unimportant);actions.add(all);actions.add(none);
        JPanel bottom=new JPanel(new BorderLayout());bottom.add(actions,BorderLayout.WEST);JPanel finish=new JPanel(new FlowLayout(FlowLayout.RIGHT));finish.add(clear);finish.add(cancel);bottom.add(finish,BorderLayout.EAST);add(bottom,BorderLayout.SOUTH);
        clear.addActionListener(e->{selected=model.selectedIds();dispose();});cancel.addActionListener(e->dispose());
        getRootPane().setBorder(javax.swing.BorderFactory.createEmptyBorder(10,10,10,10));ThemeStyle.apply(this,ThemeStyle.currentName());DialogTitleBar.install(this);setMinimumSize(new Dimension(760,430));pack();setLocationRelativeTo(owner);
    }
    List<ObjectId> selectedIds(){return selected;}
    private static final class TaskTableModel extends AbstractTableModel {
        private final List<Task> tasks;private final boolean[] checked;
        private final String[] columns={"Clear?","Task","Date","Time","Important"};
        private final boolean twentyFourHour;
        TaskTableModel(List<Task> tasks,boolean twentyFourHour){this.tasks=List.copyOf(tasks);this.twentyFourHour=twentyFourHour;checked=new boolean[tasks.size()];for(int i=0;i<tasks.size();i++)checked[i]=!tasks.get(i).important();}
        public int getRowCount(){return tasks.size();}public int getColumnCount(){return columns.length;}public String getColumnName(int c){return columns[c];}
        public Class<?> getColumnClass(int c){return c==0||c==4?Boolean.class:String.class;}
        public boolean isCellEditable(int r,int c){return c==0;}
        public Object getValueAt(int r,int c){Task t=tasks.get(r);return switch(c){case 0->checked[r];case 1->t.title();case 2->t.start().toLocalDate().toString();case 3->ClockFormat.format(t.start().toLocalTime(),twentyFourHour)+"–"+ClockFormat.format(t.end().toLocalTime(),twentyFourHour);case 4->t.important();default->"";};}
        public void setValueAt(Object value,int r,int c){if(c==0){checked[r]=Boolean.TRUE.equals(value);fireTableCellUpdated(r,c);}}
        void selectUnimportant(){for(int i=0;i<tasks.size();i++)checked[i]=!tasks.get(i).important();fireTableDataChanged();}
        void selectAll(){java.util.Arrays.fill(checked,true);fireTableDataChanged();}
        void selectNone(){java.util.Arrays.fill(checked,false);fireTableDataChanged();}
        List<ObjectId> selectedIds(){List<ObjectId> out=new ArrayList<>();for(int i=0;i<tasks.size();i++)if(checked[i])out.add(tasks.get(i).id());return List.copyOf(out);}
    }
}
