package kz.qaita;
import kz.qaita.application.service.*;
import kz.qaita.infrastructure.*;
import kz.qaita.ui.*;
import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;

// Нақты Swing компоненттерін дисплейсіз PNG суретіне шығару.
public final class UiPreview {
    private static void layout(Component c){if(c instanceof Container container){if(container.getLayout() instanceof BoxLayout box)box.invalidateLayout(container);container.doLayout();for(Component child:container.getComponents())layout(child);}}
    private static JButton button(Container c,String label){for(Component child:c.getComponents()){if(child instanceof JButton b&&label.equals(b.getText()))return b;if(child instanceof Container nested){JButton result=button(nested,label);if(result!=null)return result;}}return null;}
    private static JTabbedPane tabs(Container c){for(Component child:c.getComponents()){if(child instanceof JTabbedPane t)return t;if(child instanceof Container nested){JTabbedPane t=tabs(nested);if(t!=null)return t;}}return null;}
    public static void main(String[] args)throws Exception{
        Path out=Path.of(args.length>0?args[0]:"docs/screenshots");Files.createDirectories(out);
        Path temp=Files.createTempDirectory("qaita-preview");Database db=new Database(temp.resolve("preview.sqlite"));db.initialize();
        MarketService svc=new MarketService(new JdbcItemRepository(db),new JdbcUserRepository(db),new JdbcCategoryRepository(db),new JdbcPurchaseRepository(db));
        var categories=svc.categories();var users=svc.users();
        var commerce=new CommerceService(new JdbcCommerceRepository(db),svc);
        commerce.bind(1,"Qaita Demo 4242");commerce.add(1,java.util.List.of(1L,4L));
        MarketPanel[] ref=new MarketPanel[1];
        SwingUtilities.invokeAndWait(()->{Theme.install();ref[0]=new MarketPanel(svc,new CommerceService(new JdbcCommerceRepository(db),svc),new OutfitService(svc),categories,users,users.get(0),()->{});ref[0].setSize(1320,900);});
        SwingUtilities.invokeAndWait(()->{
            AuthPanel panel=new AuthPanel(new AccountService(new JdbcAccountRepository(db)),u->{});panel.setSize(1320,900);layout(panel);
            BufferedImage img=new BufferedImage(1320,900,BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();panel.printAll(g);g.dispose();
            try{ImageIO.write(img,"PNG",out.resolve("00-login.png").toFile());}catch(Exception e){throw new RuntimeException(e);}
        });
        for(int i=0;i<8;i++){
            final int tab=i;SwingUtilities.invokeAndWait(()->{tabs(ref[0]).setSelectedIndex(tab);if(tab==2)button(ref[0],"Образ таңдау").doClick();});
            Thread.sleep(600);
            SwingUtilities.invokeAndWait(()->{
                MarketPanel p=ref[0];layout(p);
                BufferedImage img=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);
                Graphics2D g=img.createGraphics();p.printAll(g);g.dispose();
                try{ImageIO.write(img,"PNG",out.resolve(String.format("%02d.png",tab+1)).toFile());}
                catch(Exception e){throw new RuntimeException(e);}
            });
        }
        System.exit(0);
    }
}
