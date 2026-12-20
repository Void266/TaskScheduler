package com.mycompany.taskscheduler.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.util.prefs.Preferences;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.table.JTableHeader;

public final class ThemeStyle {
    public record Palette(Color primary,Color surface,Color task,Color text,Color border,Color field) {}
    private ThemeStyle() {}
    public static Palette palette(String theme){return switch(theme){
        case "Ocean"->new Palette(new Color(41,103,138),new Color(211,235,246),new Color(222,244,255),new Color(20,48,67),new Color(41,103,138),Color.WHITE);
        case "Forest"->new Palette(new Color(72,119,83),new Color(220,239,218),new Color(236,248,220),new Color(36,65,43),new Color(72,119,83),Color.WHITE);
        case "Lavender"->new Palette(new Color(145,119,180),new Color(232,222,247),new Color(245,235,255),new Color(67,51,91),new Color(145,119,180),Color.WHITE);
        case "Sunset"->new Palette(new Color(218,113,72),new Color(255,224,203),new Color(255,238,210),new Color(104,53,34),new Color(218,113,72),Color.WHITE);
        case "Slate"->new Palette(new Color(107,122,139),new Color(220,227,235),new Color(238,243,248),new Color(42,52,64),new Color(107,122,139),Color.WHITE);
        default->new Palette(new Color(230,142,145),new Color(249,220,220),new Color(255,239,206),new Color(70,46,48),new Color(230,142,145),Color.WHITE);
    };}
    public static String currentName(){return Preferences.userNodeForPackage(ScheduleFrame.class).get("theme","Rose");}
    public static Palette current(){return palette(currentName());}
    public static void apply(JDialog dialog,String theme){
        Palette palette=palette(theme);RoundedButtonUI.setTheme(theme);dialog.getContentPane().setBackground(palette.surface());applyTo(dialog.getContentPane(),palette);
    }
    private static void applyTo(Container parent,Palette palette){
        for(Component component:parent.getComponents()){
            if(component instanceof Container child)applyTo(child,palette);
            if(component instanceof AbstractButton button){button.setUI(new RoundedButtonUI());button.setBackground(palette.surface());button.setForeground(palette.text());}
            if(component instanceof JTextField text){styleInput(text,palette);}
            if(component instanceof JTextArea text){text.setBackground(palette.field());text.setForeground(palette.text());text.setCaretColor(palette.text());text.setBorder(javax.swing.BorderFactory.createEmptyBorder(6,8,6,8));}
            if(component instanceof JSpinner spinner){spinner.setBackground(palette.field());spinner.setBorder(new RoundedBorder(palette.border(),16));}
            if(component instanceof JComboBox<?> combo){combo.setBackground(palette.field());combo.setForeground(palette.text());}
            if(component instanceof JScrollPane scroll){scroll.setBackground(palette.surface());scroll.setBorder(new RoundedBorder(palette.border(),16));JViewport viewport=scroll.getViewport();viewport.setBackground(palette.field());}
            if(component instanceof JTable table){table.setBackground(palette.field());table.setForeground(palette.text());table.setGridColor(palette.border());table.setSelectionBackground(palette.primary());table.setSelectionForeground(Color.WHITE);JTableHeader header=table.getTableHeader();header.setBackground(palette.primary());header.setForeground(Color.WHITE);}
            if(component instanceof JLabel label)label.setForeground(palette.text());
            if(component instanceof javax.swing.JPanel panel)panel.setBackground(palette.surface());
        }
    }
    private static void styleInput(javax.swing.text.JTextComponent input,Palette palette){input.setBackground(palette.field());input.setForeground(palette.text());input.setCaretColor(palette.text());input.setBorder(new RoundedBorder(palette.border(),16));}
}
