package kz.qaita.ui;
import kz.qaita.application.service.AccountService;
import kz.qaita.domain.*;
import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public final class AuthPanel extends JPanel {
    private final AccountService auth;
    private final Consumer<User> success;
    private final CardLayout cards=new CardLayout();
    private final JPanel forms=new JPanel(cards);
    private final JLabel status=Theme.muted(" ");
    private boolean busy;
    public AuthPanel(AccountService auth,Consumer<User> success){
        super(new BorderLayout(30,0));this.auth=auth;this.success=success;
        setBackground(Theme.BG);setBorder(Theme.padding(35,40,35,40));
        Theme.RoundedPanel hero=new Theme.RoundedPanel(Theme.PINK);hero.setLayout(new BorderLayout(0,16));
        hero.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(26,24,26,24)));
        JPanel copy=Theme.column();copy.add(Theme.label("Qaita",42,Font.BOLD,Theme.DARK_ROSE));
        copy.add(Box.createVerticalStrut(12));copy.add(Theme.label("Киімге екінші өмір.",25,Font.BOLD,Theme.INK));
        copy.add(Box.createVerticalStrut(8));copy.add(Theme.muted("Тауар табыңыз. Образ жинаңыз. Қайта сатыңыз."));hero.add(copy,BorderLayout.NORTH);
        JPanel photos=new JPanel(new GridLayout(2,2,8,8));photos.setOpaque(false);
        for(String key:new String[]{"blazer","loafers","tote","sweater"}){
            ProductPhoto p=new ProductPhoto(180);p.setItem(ItemFactory.create(0,new User(0,"","",""),new Category(1,"CLOTHING","Киім"),"","","",Condition.GOOD,0,Status.ACTIVE,key,null,""));photos.add(p);
        }
        hero.add(photos,BorderLayout.CENTER);hero.setPreferredSize(new Dimension(485,690));add(hero,BorderLayout.WEST);
        forms.setOpaque(false);forms.add(loginForm(),"login");forms.add(registerForm(),"register");add(forms,BorderLayout.CENTER);
        status.setBorder(Theme.padding(12,0,0,0));add(status,BorderLayout.SOUTH);
    }
    private JPanel form(String title,String subtitle){
        JPanel p=Theme.column();p.setBorder(Theme.padding(24,30,24,30));
        p.add(Theme.heading(title));p.add(Box.createVerticalStrut(6));p.add(Theme.muted(subtitle));p.add(Box.createVerticalStrut(24));return p;
    }
    private void field(JPanel p,String title,JComponent input){
        JLabel l=Theme.muted(title);l.setAlignmentX(LEFT_ALIGNMENT);p.add(l);p.add(Box.createVerticalStrut(5));input.setAlignmentX(LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE,43));input.setPreferredSize(new Dimension(350,39));p.add(input);p.add(Box.createVerticalStrut(14));
    }
    private JPanel loginForm(){
        JPanel p=form("Қош келдіңіз!","Qaita аккаунтыңызға кіріңіз.");
        JTextField login=new JTextField();JPasswordField password=new JPasswordField();
        field(p,"Логин",login);field(p,"Құпиясөз",password);
        JButton enter=Theme.button("Кіру",true),register=Theme.button("Тіркелу",false),demo=Theme.button("Демо деректерін толтыру",false);
        enter.setAlignmentX(LEFT_ALIGNMENT);p.add(enter);p.add(Box.createVerticalStrut(10));
        JPanel line=Theme.row();line.setAlignmentX(LEFT_ALIGNMENT);line.add(register);line.add(demo);line.setMaximumSize(new Dimension(Integer.MAX_VALUE,45));p.add(line);
        p.add(Box.createVerticalStrut(16));p.add(Theme.muted("Демо: aida / Qaita2026!"));p.add(Box.createVerticalGlue());
        Runnable submit=()->{
            if(busy)return;String username=login.getText();char[] pass=password.getPassword();password.setText("");
            go(enter,()->auth.login(username,pass));
        };
        enter.addActionListener(e->submit.run());password.addActionListener(e->submit.run());
        register.addActionListener(e->{if(!busy){status.setText(" ");cards.show(forms,"register");}});
        demo.addActionListener(e->{if(!busy){login.setText("aida");password.setText("Qaita2026!");}});return p;
    }
    private JPanel registerForm(){
        JPanel p=form("Аккаунт ашу","Өз профиліңізді жасап, киім сатуды бастаңыз.");
        JTextField name=new JTextField(),login=new JTextField(),phone=new JTextField();JPasswordField password=new JPasswordField();
        JComboBox<String> city=new JComboBox<>(new String[]{"Алматы","Астана","Шымкент","Қарағанды","Ақтөбе","Павлодар","Қостанай","Ақтау","Тараз","Өскемен","Семей","Атырау","Қызылорда","Орал","Талдықорған"});
        city.setEditable(true);
        field(p,"Аты",name);field(p,"Логин (латын әріптері)",login);field(p,"Телефон",phone);field(p,"Қала",city);field(p,"Құпиясөз",password);
        JButton create=Theme.button("Аккаунт ашу",true),back=Theme.button("Кіруге оралу",false);JPanel row=Theme.row();row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(create);row.add(back);p.add(row);p.add(Box.createVerticalGlue());
        create.addActionListener(e->{if(busy)return;String n=name.getText(),l=login.getText(),ph=phone.getText(),ct=String.valueOf(city.getEditor().getItem());char[] pass=password.getPassword();password.setText("");go(create,()->auth.register(l,pass,n,ph,ct));});
        back.addActionListener(e->{if(!busy){status.setText(" ");cards.show(forms,"login");}});return p;
    }
    private void go(JButton button,java.util.concurrent.Callable<User> task){
        busy=true;button.setEnabled(false);status.setText("Тексерілуде…");
        Async.run(task,user->{busy=false;button.setEnabled(true);success.accept(user);},err->{busy=false;button.setEnabled(true);status.setText(err.getMessage());JOptionPane.showMessageDialog(this,err.getMessage(),"Қате",JOptionPane.ERROR_MESSAGE);});
    }
}
