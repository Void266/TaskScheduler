package com.mycompany.taskscheduler.ui;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/** Renders transparent application artwork at the display's available pixel density. */
final class IconImages {
    private static final String ROOT="/com/mycompany/taskscheduler/logo/";
    private static final Map<String,BufferedImage> sources=new HashMap<>();
    private static final Map<String,ImageIcon> icons=new HashMap<>();
    private IconImages() {}

    static synchronized ImageIcon icon(String name,int width,int height){
        String key=name+"/"+width+"x"+height;
        if(icons.containsKey(key))return icons.get(key);
        BufferedImage source=source(name);
        if(source==null)return null;
        Image image=new BaseMultiResolutionImage(
                render(source,width,height),render(source,width*2,height*2),render(source,width*3,height*3));
        ImageIcon icon=new ImageIcon(image);icons.put(key,icon);return icon;
    }
    static synchronized BufferedImage source(String name){
        if(sources.containsKey(name))return sources.get(name);
        try(var stream=IconImages.class.getResourceAsStream(ROOT+name)){
            BufferedImage image=stream==null?null:ImageIO.read(stream);
            sources.put(name,image);return image;
        }catch(IOException ex){return null;}
    }
    private static BufferedImage render(BufferedImage source,int width,int height){
        double scale=Math.min((double)width/source.getWidth(),(double)height/source.getHeight());
        int w=Math.max(1,(int)Math.round(source.getWidth()*scale));
        int h=Math.max(1,(int)Math.round(source.getHeight()*scale));
        BufferedImage current=source;
        while(current.getWidth()!=w||current.getHeight()!=h){
            int nextW=current.getWidth()>w?Math.max(w,current.getWidth()/2):w;
            int nextH=current.getHeight()>h?Math.max(h,current.getHeight()/2):h;
            BufferedImage next=new BufferedImage(nextW,nextH,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=next.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            g.drawImage(current,0,0,nextW,nextH,null);g.dispose();current=next;
        }
        BufferedImage canvas=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=canvas.createGraphics();
        g.drawImage(current,(width-w)/2,(height-h)/2,null);g.dispose();return canvas;
    }
}
