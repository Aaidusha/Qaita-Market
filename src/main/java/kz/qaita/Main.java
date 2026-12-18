package kz.qaita;
import kz.qaita.domain.*;
import kz.qaita.application.service.*;
import kz.qaita.infrastructure.*;
import kz.qaita.ui.*;
import javax.swing.*;
import java.awt.*;
import java.util.List;

public final class Main {
    private record Startup(MarketService service,AccountService auth,CommerceService commerce,OutfitService stylist,List<Category> categories,List<User> users){}
    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            Theme.install();
            UIManager.put("OptionPane.yesButtonText","Иә");UIManager.put("OptionPane.noButtonText","Жоқ");
            UIManager.put("FileChooser.openButtonText","Ашу");UIManager.put("FileChooser.cancelButtonText","Бас тарту");UIManager.put("FileChooser.lookInLabelText","Қалта:");UIManager.put("FileChooser.fileNameLabelText","Файл атауы:");UIManager.put("FileChooser.filesOfTypeLabelText","Файл түрі:");
            UIManager.put("OptionPane.okButtonText","Жарайды");UIManager.put("OptionPane.cancelButtonText","Бас тарту");
            JFrame loading=new JFrame("Qaita");loading.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            JLabel label=Theme.label("Дерекқор жүктелуде…",18,Font.BOLD,Theme.INK);label.setHorizontalAlignment(SwingConstants.CENTER);
            loading.add(label);loading.setSize(380,160);loading.setLocationRelativeTo(null);loading.setVisible(true);
            Async.run(()->{
                Database db=Database.production();db.initialize();
                MarketService svc=new MarketService(new JdbcItemRepository(db),new JdbcUserRepository(db),new JdbcCategoryRepository(db),new JdbcPurchaseRepository(db));
                return new Startup(svc,new AccountService(new JdbcAccountRepository(db)),new CommerceService(new JdbcCommerceRepository(db),svc),new OutfitService(svc),svc.categories(),svc.users());
            },startup->{JFrame frame=new JFrame("Qaita — Киімдерді сатып алу және сату платформасы");frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);showLogin(frame,startup);frame.setSize(1320,900);frame.setMinimumSize(new Dimension(1080,760));frame.setLocationRelativeTo(null);loading.dispose();frame.setVisible(true);},
                error->{JOptionPane.showMessageDialog(loading,"Қосымшаны іске қосу мүмкін болмады: "+error.getMessage(),"Қате",JOptionPane.ERROR_MESSAGE);error.printStackTrace();loading.dispose();});
        });
    }
    private static void showLogin(JFrame frame,Startup startup){
        frame.setContentPane(new AuthPanel(startup.auth(),user->{
            frame.setContentPane(new MarketPanel(startup.service(),startup.commerce(),startup.stylist(),startup.categories(),startup.users(),user,()->showLogin(frame,startup)));
            frame.revalidate();frame.repaint();
        }));
        frame.revalidate();frame.repaint();
    }
}
