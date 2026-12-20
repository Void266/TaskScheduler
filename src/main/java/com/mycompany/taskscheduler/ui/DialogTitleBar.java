package com.mycompany.taskscheduler.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

final class DialogTitleBar {
    private DialogTitleBar() {}
    static void install(JDialog dialog) {
        dialog.setUndecorated(true);
        java.awt.Container content=dialog.getContentPane();
        JPanel shell=new JPanel(new BorderLayout());
        ThemeStyle.Palette palette=ThemeStyle.current();
        shell.setBackground(palette.surface());
        shell.setBorder(BorderFactory.createLineBorder(palette.border()));
        BackgroundPanel bar=new BackgroundPanel();bar.setLayout(new BorderLayout());bar.setBackground(palette.surface());
        java.util.prefs.Preferences prefs=java.util.prefs.Preferences.userNodeForPackage(ScheduleFrame.class);
        String mode=prefs.get("backgroundMode","Main background");
        if(mode.equals("Main background")||mode.equals("Both"))bar.setImagePath(prefs.get("backgroundImage",""));
        bar.setBorder(BorderFactory.createEmptyBorder(3,10,3,4));
        JLabel title=new JLabel(dialog.getTitle());title.setForeground(palette.text());
        JPanel identity=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT,6,0));identity.setOpaque(false);identity.add(LogoAssets.label(20,20));identity.add(title);bar.add(identity,BorderLayout.CENTER);
        JButton close=new JButton("×");close.setToolTipText("Close");close.setFocusable(false);close.setPreferredSize(new Dimension(38,26));
        close.addActionListener(e->dialog.dispatchEvent(new WindowEvent(dialog,WindowEvent.WINDOW_CLOSING)));
        bar.add(close,BorderLayout.EAST);
        MouseAdapter drag=new MouseAdapter(){
            private Point origin,location;
            public void mousePressed(MouseEvent e){if(javax.swing.SwingUtilities.isLeftMouseButton(e)){origin=e.getLocationOnScreen();location=dialog.getLocation();}}
            public void mouseDragged(MouseEvent e){if(origin!=null){Point p=e.getLocationOnScreen();dialog.setLocation(location.x+p.x-origin.x,location.y+p.y-origin.y);}}
        };
        bar.addMouseListener(drag);bar.addMouseMotionListener(drag);identity.addMouseListener(drag);identity.addMouseMotionListener(drag);title.addMouseListener(drag);title.addMouseMotionListener(drag);
        shell.add(bar,BorderLayout.NORTH);shell.add(content,BorderLayout.CENTER);dialog.setContentPane(shell);
    }
}
