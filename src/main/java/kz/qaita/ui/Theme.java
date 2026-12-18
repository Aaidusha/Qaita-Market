package kz.qaita.ui;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

public final class Theme {
    public static final Color PINK = Color.decode("#FDE8EF"), ROSE = Color.decode("#F7B6C8"),
        YELLOW = Color.decode("#FFF6D6"), GOLD = Color.decode("#FDE68A"), WHITE=Color.WHITE,
        INK=Color.decode("#1F2937"), MUTED=Color.decode("#6B7280"), LINE=Color.decode("#EBDDE1"),
        BG=Color.decode("#FFFAFB"), DARK_ROSE=Color.decode("#A33860");
    private Theme(){}
    public static void install(){
        FlatLightLaf.setup();
        UIManager.put("defaultFont",new Font("SansSerif",Font.PLAIN,14));
        UIManager.put("Button.arc",26);UIManager.put("Component.arc",12);UIManager.put("TextComponent.arc",12);
        UIManager.put("Component.focusColor",ROSE);UIManager.put("TabbedPane.underlineColor",DARK_ROSE);
        UIManager.put("TabbedPane.selectedBackground",PINK);UIManager.put("TabbedPane.tabHeight",43);
        UIManager.put("Panel.background",BG);UIManager.put("Label.foreground",INK);
        UIManager.put("Component.borderColor",LINE);UIManager.put("ScrollPane.border",BorderFactory.createEmptyBorder());
        UIManager.put("OptionPane.background",WHITE);UIManager.put("Table.selectionBackground",PINK);
        UIManager.put("Table.selectionForeground",INK);
    }
    public static JLabel label(String text,int size,int style,Color color){
        JLabel l=new JLabel(text);l.setFont(new Font("SansSerif",style,size));l.setForeground(color);return l;
    }
    public static JLabel heading(String text){return label(text,26,Font.BOLD,INK);}
    public static JLabel muted(String text){return label(text,13,Font.PLAIN,MUTED);}
    public static JPanel column(){JPanel p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;}
    public static JPanel row(){JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT,10,0));p.setOpaque(false);return p;}
    public static Border padding(int a,int b,int c,int d){return BorderFactory.createEmptyBorder(a,b,c,d);}
    public static JButton button(String text,boolean primary){return new PillButton(text,primary);}
    public static String money(int n){return NumberFormat.getIntegerInstance(Locale.forLanguageTag("kk-KZ")).format(n)+" ₸";}
    public static JScrollPane scroll(Component c){
        JScrollPane s=new JScrollPane(c);s.setBorder(null);s.getVerticalScrollBar().setUnitIncrement(18);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);s.getViewport().setBackground(BG);return s;
    }
    public static final class RoundedBorder extends AbstractBorder {
        private final Color color; private final int radius;
        public RoundedBorder(Color color,int radius){this.color=color;this.radius=radius;}
        @Override public void paintBorder(Component c,Graphics g,int x,int y,int width,int height){
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);g2.drawRoundRect(x,y,width-1,height-1,radius,radius);g2.dispose();
        }
    }
    public static final class RoundedPanel extends JPanel{
        private final Color fill;
        public RoundedPanel(Color fill){this.fill=fill;setOpaque(false);setBorder(new RoundedBorder(LINE,22));}
        @Override protected void paintComponent(Graphics g){
            Graphics2D g2=(Graphics2D)g.create();g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);g2.fillRoundRect(0,0,getWidth(),getHeight(),22,22);g2.dispose();super.paintComponent(g);
        }
    }
    private static final class PillButton extends JButton {
        private final boolean primary;
        PillButton(String text,boolean primary){
            super(text);this.primary=primary;setContentAreaFilled(false);setFocusPainted(false);setOpaque(false);
            setBorder(padding(9,18,9,18));setForeground(INK);setFont(getFont().deriveFont(Font.BOLD,13f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g){
            Graphics2D g2=(Graphics2D)g.create();g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill=primary?ROSE:getClientProperty("qaita.fill") instanceof Color color?color:WHITE;
            if(!isEnabled())fill=Color.decode("#ECE8E9");
            else if(getModel().isPressed())fill=primary?Color.decode("#EAA3B9"):PINK;
            else if(getModel().isRollover())fill=primary?Color.decode("#F9C9D7"):PINK;
            g2.setColor(fill);g2.fillRoundRect(0,0,getWidth(),getHeight(),30,30);
            g2.setColor(isFocusOwner()?DARK_ROSE:LINE);g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,30,30);
            g2.dispose();super.paintComponent(g);
        }
    }
}
