package com.mycompany.taskscheduler.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.border.AbstractBorder;

public final class RoundedBorder extends AbstractBorder {
    private final Color color;
    private final int arc;
    public RoundedBorder(){this(ThemeStyle.current().border(),16);}
    public RoundedBorder(Color color,int arc){this.color=color;this.arc=arc;}
    @Override public void paintBorder(Component c,Graphics graphics,int x,int y,int width,int height){
        Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(color);g.drawRoundRect(x,y,width-1,height-1,arc,arc);g.dispose();
    }
    @Override public Insets getBorderInsets(Component c){return new Insets(7,10,7,10);}
    @Override public Insets getBorderInsets(Component c,Insets insets){insets.set(7,10,7,10);return insets;}
}
