package com.mycompany.taskscheduler.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Color;
import java.awt.Image;
import java.awt.Point;
import java.awt.RenderingHints;
import java.nio.file.Path;
import javax.swing.JPanel;
import javax.swing.ImageIcon;
import javax.swing.JViewport;

final class BackgroundPanel extends JPanel {
    private Image image;
    private Color imageScrim;
    BackgroundPanel(){setOpaque(true);}
    boolean hasImage(){return image!=null;}
    void setImageScrim(Color color){imageScrim=color;repaint();}
    void setImagePath(String path){image=null;if(path!=null&&!path.isBlank())try{image=new ImageIcon(Path.of(path).toString()).getImage();if(image.getWidth(this)<1)image=null;}catch(RuntimeException ignored){}repaint();}
    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);if(image==null)return;
        int width=getWidth(),height=getHeight(),x=0,y=0;
        if(getParent() instanceof JViewport viewport){
            width=viewport.getExtentSize().width;height=viewport.getExtentSize().height;
            Point position=viewport.getViewPosition();x=position.x;y=position.y;
        }
        if(width<=0||height<=0)return;
        Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double scale=Math.max((double)width/image.getWidth(this),(double)height/image.getHeight(this));
        int w=(int)(image.getWidth(this)*scale),h=(int)(image.getHeight(this)*scale);
        g.drawImage(image,x+(width-w)/2,y+(height-h)/2,w,h,this);
        if(imageScrim!=null){g.setColor(imageScrim);g.fillRect(x,y,width,height);}
        g.dispose();
    }
}
