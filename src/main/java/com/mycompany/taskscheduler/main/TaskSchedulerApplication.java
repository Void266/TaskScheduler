package com.mycompany.taskscheduler.main;

import com.mycompany.taskscheduler.repository.TaskRepository;
import com.mycompany.taskscheduler.service.TaskService;
import com.mycompany.taskscheduler.ui.ScheduleFrame;
import com.mycompany.taskscheduler.ui.RoundedButtonUI;
import java.awt.EventQueue;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

public final class TaskSchedulerApplication {
    private static ApplicationActivation activation;
    private TaskSchedulerApplication(){}
    public static void main(String[] args){
        try {
            activation = ApplicationActivation.acquire(ApplicationActivation.defaultDirectory());
            if (activation == null) return;
        } catch (java.io.IOException ex) {
            EventQueue.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Could not access Task Scheduler's launch files.", "Startup error", JOptionPane.ERROR_MESSAGE));
            return;
        }
        EventQueue.invokeLater(()->{
        try{try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}catch(Exception ignored){/* Swing's default look and feel is a safe fallback. */}RoundedButtonUI.install();TaskService service=new TaskService(new TaskRepository());ScheduleFrame frame=new ScheduleFrame(service);frame.setVisible(true);frame.setExtendedState(java.awt.Frame.MAXIMIZED_BOTH);activation.watch(frame);}
        catch(RuntimeException e){try{activation.close();}catch(java.io.IOException ignored){}JOptionPane.showMessageDialog(null,e.getMessage()==null?"Could not start Task Scheduler.":e.getMessage(),"Startup error",JOptionPane.ERROR_MESSAGE);}
    });}
}
