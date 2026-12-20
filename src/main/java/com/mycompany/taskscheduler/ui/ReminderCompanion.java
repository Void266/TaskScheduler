package com.mycompany.taskscheduler.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;

/** Small animated reminder shown above the desktop. */
final class ReminderCompanion extends JWindow {
    private final JLabel caption=new ContrastLabel(),clock=new ContrastLabel(),details=new JLabel();
    private final class ContrastLabel extends JLabel {
        @Override protected void paintComponent(Graphics graphics){
            if(body.hasImage() && getText()!=null){
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setFont(getFont());g.setColor(new Color(255,255,255,210));
                int x=getInsets().left,y=getBaseline(getWidth(),getHeight());
                for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)
                    if(dx!=0||dy!=0)g.drawString(getText(),x+dx,y+dy);
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }
    private final JButton stop=new JButton("Stop");
    private boolean compact;
    private final CardLayout cards=new CardLayout();
    private final JPanel content=new JPanel(cards){
        @Override public Dimension getPreferredSize(){
            return getComponentCount()==2?getComponent(compact?1:0).getPreferredSize():super.getPreferredSize();
        }
    };
    private final JButton restore=new JButton();
    private final BackgroundPanel body=new BackgroundPanel();
    private String backgroundPath,backgroundTheme;
    private int mascotOffset;
    private final JLabel mascot=new JLabel("",SwingConstants.CENTER){
        @Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.translate(0,mascotOffset);super.paintComponent(g);g.dispose();}
    };
    private final Timer animation;
    private int tick;
    private boolean alarm;
    private String mode="";
    private Point dragOrigin,windowOrigin;
    private boolean positioned;
    ReminderCompanion(Runnable stopAlarm,Runnable restoreTimer){
        GraphicsDevice device=getGraphicsConfiguration().getDevice();
        if(device.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT)){
            setBackground(new Color(0,0,0,0));
        }
        content.setOpaque(false);
        body.setLayout(new BorderLayout(8,4));body.setBackground(ThemeStyle.current().surface());
        body.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ThemeStyle.current().border()),BorderFactory.createEmptyBorder(8,10,8,10)));
        JPanel mascotArea=new JPanel(new GridBagLayout());mascotArea.setOpaque(false);
        mascotArea.setPreferredSize(new Dimension(60,60));mascotArea.add(mascot);
        body.add(mascotArea,BorderLayout.WEST);JPanel text=new JPanel(new BorderLayout());text.setOpaque(false);text.add(caption,BorderLayout.NORTH);clock.setFont(clock.getFont().deriveFont(Font.BOLD,24f));text.add(clock,BorderLayout.CENTER);JPanel bottom=new JPanel(new BorderLayout());bottom.setOpaque(false);bottom.add(details,BorderLayout.NORTH);bottom.add(stop,BorderLayout.SOUTH);text.add(bottom,BorderLayout.SOUTH);body.add(text,BorderLayout.CENTER);
        restore.setUI(new BasicButtonUI());
        restore.setOpaque(false);restore.setContentAreaFilled(false);restore.setBorderPainted(false);
        restore.setBorder(BorderFactory.createEmptyBorder(2,2,2,2));
        restore.setIcon(IconImages.icon("break-time.png",48,48));
        restore.setPreferredSize(new Dimension(52,52));restore.setToolTipText("Show timer");
        restore.getAccessibleContext().setAccessibleName("Show timer");restore.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        restore.addActionListener(e->restoreTimer.run());
        content.add(body,"expanded");content.add(restore,"compact");setContentPane(content);
        stop.addActionListener(e->stopAlarm.run());setAlwaysOnTop(true);setFocusableWindowState(true);
        java.awt.event.MouseAdapter drag=new java.awt.event.MouseAdapter(){
            public void mousePressed(java.awt.event.MouseEvent e){dragOrigin=e.getLocationOnScreen();windowOrigin=getLocation();}
            public void mouseDragged(java.awt.event.MouseEvent e){if(dragOrigin!=null){Point p=e.getLocationOnScreen();setLocation(windowOrigin.x+p.x-dragOrigin.x,windowOrigin.y+p.y-dragOrigin.y);positioned=true;}}
        };
        for(Component component:new Component[]{body,text,caption,clock,mascot,mascotArea}){component.addMouseListener(drag);component.addMouseMotionListener(drag);component.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));}
        animation=new Timer(140,e->{tick++;int shift=mode.equals("start")||mode.equals("end")?3:1;mascotOffset=(int)(Math.sin(tick*0.7)*shift);mascot.repaint();});animation.start();
    }
    void showState(String state,String label,String value,boolean isAlarm){
        updateBackground();
        compact=false;
        cards.show(content,"expanded");
        details.setVisible(false);
        if(!mode.equals(state)){
            var icon=IconImages.icon("companion-"+state+".png",48,48);
            if(icon!=null){mascot.setIcon(icon);mascot.setPreferredSize(new Dimension(56,56));}
        }
        mode=state;alarm=isAlarm;caption.setText(label);clock.setText(value);stop.setText(isAlarm?"Stop alarm":"Hide timer");stop.setVisible(true);pack();
        positionAndShow();
    }
    private void updateBackground(){
        String path=TaskReminders.PREFS.get("backgroundImage","");
        String theme=ThemeStyle.currentName();
        if(!path.equals(backgroundPath)){body.setImagePath(path);backgroundPath=path;}
        if(!theme.equals(backgroundTheme)){
            var palette=ThemeStyle.palette(theme);Color surface=palette.surface();
            body.setBackground(surface);
            body.setImageScrim(new Color(surface.getRed(),surface.getGreen(),surface.getBlue(),85));
            body.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(palette.border()),BorderFactory.createEmptyBorder(8,10,8,10)));
            for(JLabel label:new JLabel[]{caption,clock,details})label.setForeground(palette.text());
            backgroundTheme=theme;
        }
    }
    void showCompact(String label){
        if(alarm)return;
        compact=true;
        cards.show(content,"compact");restore.setToolTipText("Show timer · "+label);pack();positionAndShow();
    }
    private void positionAndShow(){
        Rectangle bounds=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        if(!positioned){setLocation(bounds.x+bounds.width-getWidth()-16,bounds.y+bounds.height-getHeight()-16);positioned=true;}
        else setLocation(Math.max(bounds.x,Math.min(getX(),bounds.x+bounds.width-getWidth())),
                Math.max(bounds.y,Math.min(getY(),bounds.y+bounds.height-getHeight())));
        if(!isVisible())setVisible(true);
    }
    void setAlarmDetails(String message){
        if(!message.contains("\n"))return;
        String safe=message.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\n","<br>");
        details.setText("<html>"+safe+"</html>");details.setVisible(true);pack();
    }
    boolean isAlarm(){return alarm;}
    void setCompletionAction(boolean complete){stop.setText(complete?"Stop & complete":"Stop alarm");}
    void hideTimer(){if(!alarm)setVisible(false);}
    void dismissAlarm(){alarm=false;setVisible(false);}
    void shutdown(){animation.stop();dispose();}
}
