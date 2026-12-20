package com.mycompany.taskscheduler.ui;

import java.awt.Image;
import java.awt.Window;
import java.util.ArrayList;
import javax.swing.JLabel;

public final class LogoAssets {
    private LogoAssets() {}
    public static void applyWindowIcon(Window window){
        var images=new ArrayList<Image>();
        for(int size:new int[]{16,24,32,48,64,128,256}){
            var icon=IconImages.icon("Logo.png",size,size);
            if(icon!=null)images.add(icon.getImage());
        }
        if(!images.isEmpty())window.setIconImages(images);
    }
    public static JLabel label(int width,int height){
        var icon=IconImages.icon("Logo.png",width,height);
        return icon==null?new JLabel():new JLabel(icon);
    }
}
