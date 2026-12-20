package com.mycompany.taskscheduler.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;

public final class RoundedButtonUI extends BasicButtonUI {
    private static Color normal=new Color(244,226,241),hover=new Color(235,207,230),pressed=new Color(219,184,214),selected=new Color(220,195,226),selectedHover=new Color(207,177,217);
    public static ComponentUI createUI(JComponent component){return new RoundedButtonUI();}
    public static void install(){UIManager.put("ButtonUI",RoundedButtonUI.class.getName());setTheme(ThemeStyle.currentName());}
    public static void setTheme(String theme){ThemeStyle.Palette p=ThemeStyle.palette(theme);normal=blend(p.surface(),p.field(),0.72);hover=blend(p.surface(),p.primary(),0.12);pressed=blend(p.surface(),p.primary(),0.26);selected=blend(p.surface(),p.primary(),0.42);selectedHover=blend(p.surface(),p.primary(),0.55);}
    private static Color blend(Color base,Color accent,double amount){return new Color((int)(base.getRed()*(1-amount)+accent.getRed()*amount),(int)(base.getGreen()*(1-amount)+accent.getGreen()*amount),(int)(base.getBlue()*(1-amount)+accent.getBlue()*amount));}
    @Override protected void installDefaults(AbstractButton button){
        super.installDefaults(button);button.setOpaque(false);button.setContentAreaFilled(false);button.setBorderPainted(false);button.setFocusPainted(false);button.setMargin(new Insets(7,13,7,13));
    }
    @Override public void update(Graphics graphics,JComponent component){paint(graphics,component);}
    @Override public void paint(Graphics graphics,JComponent component){
        AbstractButton button=(AbstractButton)component;Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        boolean isSelected=button.getModel().isSelected();
        Color fill=isSelected?(button.getModel().isPressed()||button.getModel().isRollover()?selectedHover:selected):(button.getModel().isPressed()?pressed:button.getModel().isRollover()?hover:normal);
        g.setColor(fill);g.fillRoundRect(1,1,button.getWidth()-3,button.getHeight()-3,18,18);
        if(isSelected||button.hasFocus()){g.setColor(ThemeStyle.current().primary());g.drawRoundRect(1,1,button.getWidth()-3,button.getHeight()-3,18,18);}
        g.dispose();super.paint(graphics,component);
    }
}
