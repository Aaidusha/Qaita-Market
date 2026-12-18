package kz.qaita.ui;
import kz.qaita.domain.Item;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ProductPhoto extends JComponent {
    private static final Map<String,BufferedImage> CACHE=new ConcurrentHashMap<>();
    private BufferedImage image;
    public ProductPhoto(Item item,int height){
        this(height);setItem(item);
    }
    public ProductPhoto(int height){setPreferredSize(new Dimension(210,height));setMinimumSize(new Dimension(120,height));setOpaque(false);}
    public void setItem(Item item){
        try{
            byte[] bytes=item.image();
            if(bytes!=null)image=ImageIO.read(new ByteArrayInputStream(bytes));
            else if(item.imageKey()!=null&&!item.imageKey().isBlank()){
                String key=item.imageKey();
                image=CACHE.get(key);
                if(image==null)try(InputStream in=getClass().getResourceAsStream("/images/"+key+".jpg")){
                    if(in!=null){image=ImageIO.read(in);if(image!=null)CACHE.put(key,image);}
                }
            }
        }catch(IOException ignored){image=null;}
        repaint();
    }
    @Override protected void paintComponent(Graphics g){
        Graphics2D g2=(Graphics2D)g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int w=getWidth(),h=getHeight();
        g2.setClip(new RoundRectangle2D.Double(0,0,w,h,18,18));
        g2.setColor(Color.decode("#F5EFE8"));g2.fillRect(0,0,w,h);
        if(image!=null){
            double scale=Math.min((double)w/image.getWidth(),(double)h/image.getHeight());
            int iw=(int)(image.getWidth()*scale),ih=(int)(image.getHeight()*scale);
            g2.drawImage(image,(w-iw)/2,(h-ih)/2,iw,ih,null);
        } else {
            g2.setColor(Theme.MUTED);g2.setFont(getFont()==null?new Font("SansSerif",Font.PLAIN,13):getFont());
            String msg="Фотосурет жоқ";g2.drawString(msg,(w-g2.getFontMetrics().stringWidth(msg))/2,h/2);
        }
        g2.dispose();
    }
}
