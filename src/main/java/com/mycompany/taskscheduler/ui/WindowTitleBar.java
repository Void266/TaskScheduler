package com.mycompany.taskscheduler.ui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Window controls drawn over the application's background. */
final class WindowTitleBar extends JPanel {
    private final JFrame frame;
    private Rectangle restoredBounds;

    WindowTitleBar(JFrame frame) {
        super(new BorderLayout());
        this.frame=frame;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(2,8,2,2));
        JLabel title=new JLabel("Task Scheduler");
        JPanel identity=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT,6,0));identity.setOpaque(false);
        identity.add(LogoAssets.label(20,20));identity.add(title);add(identity,BorderLayout.CENTER);
        JPanel controls=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT,4,0));
        controls.setOpaque(false);
        JButton minimize=button("−","Minimize"), maximize=button("□","Maximize or restore"), close=button("×","Close");
        controls.add(minimize);controls.add(maximize);controls.add(close);add(controls,BorderLayout.EAST);
        minimize.addActionListener(e->frame.setExtendedState(frame.getExtendedState()|Frame.ICONIFIED));
        maximize.addActionListener(e->toggleMaximized());
        close.addActionListener(e->frame.dispatchEvent(new WindowEvent(frame,WindowEvent.WINDOW_CLOSING)));
        MouseAdapter drag=new MouseAdapter(){
            private Point offset;
            public void mousePressed(MouseEvent e){if(javax.swing.SwingUtilities.isLeftMouseButton(e))offset=e.getPoint();}
            public void mouseDragged(MouseEvent e){if(offset==null||(frame.getExtendedState()&Frame.MAXIMIZED_BOTH)!=0)return;Point screen=e.getLocationOnScreen();Point local=javax.swing.SwingUtilities.convertPoint(e.getComponent(),offset,frame);frame.setLocation(screen.x-local.x,screen.y-local.y);}
            public void mouseClicked(MouseEvent e){if(javax.swing.SwingUtilities.isLeftMouseButton(e)&&e.getClickCount()==2)toggleMaximized();}
        };
        addMouseListener(drag);addMouseMotionListener(drag);identity.addMouseListener(drag);identity.addMouseMotionListener(drag);title.addMouseListener(drag);title.addMouseMotionListener(drag);
    }
    private JButton button(String text,String tip){JButton b=new JButton(text);b.setToolTipText(tip);b.setFocusable(false);b.setPreferredSize(new Dimension(38,26));return b;}
    private void toggleMaximized(){
        if((frame.getExtendedState()&Frame.MAXIMIZED_BOTH)!=0){
            frame.setExtendedState(Frame.NORMAL);
            if(restoredBounds!=null)frame.setBounds(restoredBounds);
            else{
                Rectangle area=java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                int width=Math.min(1200,area.width),height=Math.min(760,area.height);
                frame.setBounds(area.x+(area.width-width)/2,area.y+(area.height-height)/2,width,height);
            }
        }
        else{restoredBounds=frame.getBounds();frame.setExtendedState(Frame.MAXIMIZED_BOTH);}
    }
    static void enableResize(JFrame frame,JPanel content){
        int edge=5;
        MouseAdapter resize=new MouseAdapter(){
            private Rectangle bounds; private Point origin; private int direction;
            private int direction(MouseEvent e){int x=e.getX(),y=e.getY();boolean l=x<edge,r=x>=content.getWidth()-edge,t=y<edge,b=y>=content.getHeight()-edge;return (l?1:0)|(r?2:0)|(t?4:0)|(b?8:0);}
            public void mouseMoved(MouseEvent e){int d=direction(e);int cursor=switch(d){case 1->Cursor.W_RESIZE_CURSOR;case 2->Cursor.E_RESIZE_CURSOR;case 4->Cursor.N_RESIZE_CURSOR;case 8->Cursor.S_RESIZE_CURSOR;case 5->Cursor.NW_RESIZE_CURSOR;case 6->Cursor.NE_RESIZE_CURSOR;case 9->Cursor.SW_RESIZE_CURSOR;case 10->Cursor.SE_RESIZE_CURSOR;default->Cursor.DEFAULT_CURSOR;};content.setCursor(Cursor.getPredefinedCursor(cursor));}
            public void mousePressed(MouseEvent e){if((frame.getExtendedState()&Frame.MAXIMIZED_BOTH)!=0)return;direction=direction(e);if(direction!=0){bounds=frame.getBounds();origin=e.getLocationOnScreen();}}
            public void mouseDragged(MouseEvent e){if(bounds==null||origin==null)return;Point p=e.getLocationOnScreen();int dx=p.x-origin.x,dy=p.y-origin.y;Rectangle n=new Rectangle(bounds);if((direction&1)!=0){n.x+=dx;n.width-=dx;}if((direction&2)!=0)n.width+=dx;if((direction&4)!=0){n.y+=dy;n.height-=dy;}if((direction&8)!=0)n.height+=dy;Dimension min=frame.getMinimumSize();if(n.width<min.width){if((direction&1)!=0)n.x-=min.width-n.width;n.width=min.width;}if(n.height<min.height){if((direction&4)!=0)n.y-=min.height-n.height;n.height=min.height;}frame.setBounds(n);}
            public void mouseReleased(MouseEvent e){bounds=null;origin=null;}
        };
        content.setBorder(BorderFactory.createEmptyBorder(edge,edge,edge,edge));content.addMouseListener(resize);content.addMouseMotionListener(resize);
    }
}
