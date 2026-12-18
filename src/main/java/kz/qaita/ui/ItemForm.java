package kz.qaita.ui;
import kz.qaita.domain.*;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.nio.file.*;
import java.io.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;

public final class ItemForm extends JPanel{
    private final JTextField title=new JTextField(24), size=new JTextField(24), price=new JTextField(24);
    private final JTextArea description=new JTextArea(4,24);
    private final JComboBox<Category> category;
    private final JComboBox<Condition> condition=new JComboBox<>(Condition.values());
    private final JLabel fileLabel=Theme.muted("Фотосурет міндетті емес");
    private final JButton save=Theme.button("Хабарландыруды жариялау",true);
    private String imageKey="";
    private byte[] image;
    private boolean busy;
    public ItemForm(List<Category> categories,Item existing,Consumer<ItemDraft> submit){
        category=new JComboBox<>(categories.toArray(Category[]::new));
        setOpaque(false);setLayout(new BorderLayout(0,12));setBorder(Theme.padding(8,8,8,8));
        Theme.RoundedPanel fields=new Theme.RoundedPanel(Theme.WHITE);
        fields.setLayout(new GridBagLayout());fields.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(18,24,18,24)));
        GridBagConstraints c=new GridBagConstraints();c.gridx=0;c.gridy=0;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(4,6,4,6);
        addField(fields,c,0,0,2,"Тауар атауы",title);
        addField(fields,c,0,2,1,"Санат",category);
        addField(fields,c,1,2,1,"Өлшем",size);
        addField(fields,c,0,4,1,"Күйі",condition);
        addField(fields,c,1,4,1,"Бағасы (₸)",price);
        description.setLineWrap(true);description.setWrapStyleWord(true);
        JScrollPane ds=new JScrollPane(description);ds.setBorder(new Theme.RoundedBorder(Theme.LINE,12));ds.setPreferredSize(new Dimension(300,85));
        addField(fields,c,0,6,2,"Сипаттама",ds);
        JPanel upload=Theme.row();JButton choose=Theme.button("Фото таңдау",false),clear=Theme.button("Алып тастау",false);
        upload.add(choose);upload.add(clear);upload.add(fileLabel);
        addField(fields,c,0,8,2,"Фотосурет",upload);
        if(existing!=null){
            title.setText(existing.title());size.setText(existing.details().size());price.setText(Integer.toString(existing.price()));
            description.setText(existing.details().description());category.setSelectedItem(existing.category());
            condition.setSelectedItem(existing.details().condition());imageKey=existing.imageKey();image=existing.image();
            if(image!=null||!imageKey.isBlank())fileLabel.setText("Сақталған фото");
            save.setText("Өзгерістерді сақтау");
        }
        choose.addActionListener(e->{
            if(busy)return;
            JFileChooser f=new JFileChooser();f.setDialogTitle("Фотосурет таңдау");
            f.setFileFilter(new FileNameExtensionFilter("Суреттер (JPG, PNG)","jpg","jpeg","png"));
            if(f.showOpenDialog(this)==JFileChooser.APPROVE_OPTION){
                Path path=f.getSelectedFile().toPath();setBusy(true);choose.setEnabled(false);clear.setEnabled(false);
                fileLabel.setText("Фото тексерілуде…");
                Async.run(()->{
                    if(Files.size(path)>5_000_000)throw new ValidationException("Фото 5 МБ-тан аспауы керек.");
                    byte[] data=Files.readAllBytes(path);
                    BufferedImage original=ImageIO.read(new ByteArrayInputStream(data));
                    if(original==null)throw new ValidationException("Жарамды JPG немесе PNG суретін таңдаңыз.");
                    double scale=Math.min(1,1000.0/Math.max(original.getWidth(),original.getHeight()));
                    int w=Math.max(1,(int)(original.getWidth()*scale)),h=Math.max(1,(int)(original.getHeight()*scale));
                    BufferedImage resized=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=resized.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,w,h);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(original,0,0,w,h,null);g.dispose();
                    ByteArrayOutputStream out=new ByteArrayOutputStream();ImageIO.write(resized,"jpg",out);return out.toByteArray();
                },data->{image=data;imageKey="";fileLabel.setText("Фото таңдалды");setBusy(false);choose.setEnabled(true);clear.setEnabled(true);},
                   error->{fileLabel.setText("Фото өзгерген жоқ");setBusy(false);choose.setEnabled(true);clear.setEnabled(true);JOptionPane.showMessageDialog(this,error.getMessage(),"Қате",JOptionPane.ERROR_MESSAGE);});
            }
        });
        clear.addActionListener(e->{image=null;imageKey="";fileLabel.setText("Фотосурет жоқ");});
        save.addActionListener(e->{
            try{
                Category cat=(Category)category.getSelectedItem();
                if(cat==null)throw new ValidationException("Санатты таңдаңыз.");
                int value=Integer.parseInt(price.getText().strip().replace(" ",""));
                submit.accept(new ItemDraft(cat.id(),title.getText(),description.getText(),size.getText(),(Condition)condition.getSelectedItem(),value,imageKey,image));
            }catch(NumberFormatException ex){JOptionPane.showMessageDialog(this,"Бағаны бүтін санмен енгізіңіз.","Қате",JOptionPane.ERROR_MESSAGE);}
            catch(ValidationException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Қате",JOptionPane.ERROR_MESSAGE);}
        });
        JPanel footer=Theme.row();footer.add(save);
        add(fields,BorderLayout.CENTER);add(footer,BorderLayout.SOUTH);
    }
    private void addField(JPanel p,GridBagConstraints c,int x,int y,int span,String name,Component value){
        c.gridx=x;c.gridy=y;c.gridwidth=span;
        p.add(Theme.label(name,13,Font.BOLD,Theme.INK),c);c.gridy++;
        p.add(value,c);
    }
    public void setBusy(boolean b){busy=b;save.setEnabled(!b);}
    public void clear(){
        title.setText("");size.setText("");price.setText("");description.setText("");image=null;imageKey="";fileLabel.setText("Фотосурет міндетті емес");
    }
}
