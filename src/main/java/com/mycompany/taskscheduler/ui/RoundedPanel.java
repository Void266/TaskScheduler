package com.mycompany.taskscheduler.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

public final class RoundedPanel extends JPanel {
    private final int arc;
    public RoundedPanel(int arc){this.arc=arc;setOpaque(false);}
    @Override protected void paintComponent(Graphics graphics){
        Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(getBackground());g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,arc,arc);g.dispose();super.paintComponent(graphics);
    }
}
