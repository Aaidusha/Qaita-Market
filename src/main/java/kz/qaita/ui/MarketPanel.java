package kz.qaita.ui;
import kz.qaita.application.service.*;
import kz.qaita.domain.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class MarketPanel extends JPanel {
    private static final int HOME=0,CATALOG=1,STYLIST=2,CART=3,PURCHASES=4,SELL=5,MINE=6,PROFILE=7;
    private final MarketService service;
    private final CommerceService commerce;
    private final OutfitService stylist;
    private User session;
    private final Runnable logout;
    private final JLabel profileLabel=Theme.muted("");
    private final JButton logoutButton=Theme.button("Шығу",false);
    private final JComboBox<String> cityFilter=new JComboBox<>();
    private final JLabel cartCount=Theme.muted(""),cartTotal=Theme.label("0 ₸",24,Font.BOLD,Theme.DARK_ROSE),walletLabel=Theme.muted("Демо карта тіркелмеген");
    private final JPanel cartRows=Theme.column(),outfitProducts=new JPanel();
    private final JButton payButton=Theme.button("Төлеу",true),outfitAdd=Theme.button("Образды себетке қосу",true);
    private List<Item> cartItems=List.of();
    private java.util.Optional<Outfit> currentOutfit=java.util.Optional.empty();
    private long cartVersion,outfitVersion;

    private final List<Category> categories;
    private final List<String> cities;
    private final JTabbedPane tabs=new JTabbedPane();
    private final JLabel status=Theme.muted("Дайын");
    private final JPanel homeProducts=new JPanel(), catalogProducts=new JPanel(), mineProducts=new JPanel();
    private final JLabel catalogCount=Theme.muted(""), homeCount=Theme.muted(""), mineCount=Theme.muted("");
    private final JTextField search=new JTextField(11), minPrice=new JTextField(5),maxPrice=new JTextField(5);
    private final JComboBox<Object> filterCategory=new JComboBox<>();
    private final JComboBox<CatalogSort> sort=new JComboBox<>(CatalogSort.values());
    private final DefaultTableModel userModel=model("Аты","Телефон","Қала");
    private final DefaultTableModel purchaseModel=model("Тауар","Сатушы","Баға","Күні");
    private final JTable userTable=new JTable(userModel), purchaseTable=new JTable(purchaseModel);
    private ItemForm saleForm;
    private boolean mutating;
    private long catalogVersion,homeVersion,mineVersion,purchaseVersion;
    private final Timer searchDelay;

    public MarketPanel(MarketService service,CommerceService commerce,OutfitService stylist,List<Category> categories,List<User> users,User session,Runnable logout){
        super(new BorderLayout());
        this.service=service;this.commerce=commerce;this.stylist=stylist;this.session=session;this.logout=logout;this.categories=List.copyOf(categories);this.cities=java.util.stream.Stream.concat(users.stream().map(User::city),java.util.stream.Stream.of(session.city())).distinct().sorted().toList();
        JPanel root=this;root.setBackground(Theme.BG);
        root.add(header(),BorderLayout.NORTH);
        tabs.setBorder(Theme.padding(0,20,0,20));tabs.setFont(tabs.getFont().deriveFont(Font.BOLD,14f));
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.addTab("Басты бет",home());tabs.addTab("Каталог",catalog());tabs.addTab("Qaita Stylist",stylistPage());tabs.addTab("Менің себетім",cartPage());tabs.addTab("Менің сатып алуларым",purchasesPage());tabs.addTab("Сату",sell());tabs.addTab("Менің хабарландыруларым",mine());tabs.addTab("Профиль",contact());root.add(tabs,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout());footer.setBackground(Theme.WHITE);footer.setBorder(Theme.padding(8,25,8,25));
        footer.add(status,BorderLayout.WEST);footer.add(Theme.muted("Qaita  ·  Киімге екінші өмір"),BorderLayout.EAST);root.add(footer,BorderLayout.SOUTH);
        searchDelay=new Timer(300,e->refreshCatalog());searchDelay.setRepeats(false);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            public void insertUpdate(javax.swing.event.DocumentEvent e){queueSearch();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){queueSearch();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){queueSearch();}
        });
        filterCategory.addActionListener(e->queueSearch());sort.addActionListener(e->queueSearch());cityFilter.addActionListener(e->queueSearch());
        tabs.addChangeListener(e->{switch(tabs.getSelectedIndex()){case HOME->refreshHome();case CATALOG->refreshCatalog();case MINE->refreshMine();case CART->refreshCart();case PURCHASES->refreshPurchases();default->{}}});
        refreshProfile();
        refreshAll();
    }
    private JPanel header(){
        JPanel p=new JPanel(new BorderLayout());p.setBackground(Theme.WHITE);p.setBorder(Theme.padding(15,26,15,26));
        JPanel name=Theme.row();JLabel logo=Theme.label("Qaita",30,Font.BOLD,Theme.DARK_ROSE);name.add(logo);
        name.add(Theme.label("Киімге екінші өмір",14,Font.PLAIN,Theme.MUTED));p.add(name,BorderLayout.WEST);
        JPanel profile=Theme.row();profile.add(profileLabel);profile.add(logoutButton);logoutButton.addActionListener(e->{if(!mutating)logout.run();});
        p.add(profile,BorderLayout.EAST);return p;
    }
    private JPanel page(){
        JPanel p=Theme.column();p.setBorder(Theme.padding(22,10,24,10));return p;
    }
    private void left(JPanel p,Component c){if(c instanceof JComponent jc)jc.setAlignmentX(Component.LEFT_ALIGNMENT);p.add(c);}
    private void gap(JPanel p,int pixels){p.add(Box.createVerticalStrut(pixels));}
    private JPanel sectionHeader(String title,JLabel count){
        JPanel p=new JPanel(new BorderLayout());p.setOpaque(false);p.add(Theme.heading(title),BorderLayout.WEST);p.add(count,BorderLayout.EAST);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,p.getPreferredSize().height));return p;
    }
    private JScrollPane home(){
        JPanel page=page();Theme.RoundedPanel hero=new Theme.RoundedPanel(Theme.PINK);hero.setLayout(new GridLayout(1,2,15,0));
        hero.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(22,30,22,30)));
        JPanel copy=Theme.column();
        left(copy,Theme.label("Сәнді қайта аш.",36,Font.BOLD,Theme.INK));
        left(copy,Theme.label("Өзіңе ұнайтын киімді тап.",25,Font.BOLD,Theme.INK));
        gap(copy,12);left(copy,Theme.label("Киім сату, сатып алу және саналы тұтыну.",15,Font.PLAIN,Theme.MUTED));gap(copy,18);
        JPanel actions=Theme.row();JButton view=Theme.button("Каталогты қарау",true),sell=Theme.button("Киім сату",false);
        view.addActionListener(e->tabs.setSelectedIndex(CATALOG));sell.addActionListener(e->tabs.setSelectedIndex(SELL));actions.add(view);actions.add(sell);JButton look=Theme.button("Stylist",false);look.addActionListener(e->tabs.setSelectedIndex(STYLIST));actions.add(look);left(copy,actions);
        hero.add(copy);
        JPanel photo=new JPanel(new GridLayout(1,3,8,0));photo.setOpaque(false);
        for(String key:List.of("cardigan","blazer","bag")){
            ProductPhoto ph=new ProductPhoto(170);
            Category cat=new Category(1,"CLOTHING","Киім");
            ph.setItem(ItemFactory.create(0,new User(0,"","",""),cat,"","","",Condition.GOOD,0,Status.ACTIVE,key,null,""));photo.add(ph);
        }
        hero.add(photo);hero.setPreferredSize(new Dimension(1050,265));hero.setMaximumSize(new Dimension(Integer.MAX_VALUE,265));
        left(page,hero);gap(page,24);
        JPanel section=new JPanel(new BorderLayout());section.setOpaque(false);section.add(Theme.heading("Санаттар"),BorderLayout.WEST);left(page,section);gap(page,10);
        JPanel catRow=new JPanel(new GridLayout(1,3,12,0));catRow.setOpaque(false);
        for(Category cat:categories){
            JButton b=Theme.button(cat.name()+"   ›",false);b.putClientProperty("qaita.fill",Theme.YELLOW);b.addActionListener(e->{filterCategory.setSelectedItem(cat);tabs.setSelectedIndex(CATALOG);});catRow.add(b);
        }
        catRow.setMaximumSize(new Dimension(Integer.MAX_VALUE,50));left(page,catRow);gap(page,23);
        left(page,sectionHeader("Жаңа хабарландырулар",homeCount));gap(page,12);prepareGrid(homeProducts);left(page,homeProducts);gap(page,16);page.add(Box.createVerticalGlue());return Theme.scroll(page);
    }
    private JScrollPane catalog(){
        JPanel page=page();left(page,sectionHeader("Каталог",catalogCount));gap(page,5);
        left(page,Theme.muted("Өзіңізге ұнайтын киімді іздеңіз және бағасы бойынша таңдаңыз."));gap(page,15);
        Theme.RoundedPanel filters=new Theme.RoundedPanel(Theme.WHITE);
        filters.setLayout(new GridBagLayout());filters.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(12,13,12,13)));
        filterCategory.addItem("Барлық санат");categories.forEach(filterCategory::addItem);cityFilter.addItem("Барлық қала");cities.forEach(cityFilter::addItem);
        search.putClientProperty("JTextField.placeholderText","Тауар немесе қала");
        minPrice.putClientProperty("JTextField.placeholderText","0");
        maxPrice.putClientProperty("JTextField.placeholderText","Шектеусіз");
        GridBagConstraints c=new GridBagConstraints();c.gridy=0;c.gridx=0;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(4,4,4,4);
        fieldInRow(filters,c,"Іздеу",search);fieldInRow(filters,c,"Санат",filterCategory);fieldInRow(filters,c,"Ең аз баға",minPrice);fieldInRow(filters,c,"Ең көп баға",maxPrice);fieldInRow(filters,c,"Сұрыптау",sort);fieldInRow(filters,c,"Қала",cityFilter);
        JButton apply=Theme.button("Іздеу",true);apply.addActionListener(e->refreshCatalog());minPrice.addActionListener(e->refreshCatalog());maxPrice.addActionListener(e->refreshCatalog());
        JButton reset=Theme.button("Тазарту",false);reset.addActionListener(e->{search.setText("");minPrice.setText("");maxPrice.setText("");filterCategory.setSelectedIndex(0);sort.setSelectedIndex(0);cityFilter.setSelectedIndex(0);refreshCatalog();});
        c.gridy=1;c.gridx=6;c.weightx=0;filters.add(apply,c);c.gridx=7;filters.add(reset,c);
        filters.setMaximumSize(new Dimension(Integer.MAX_VALUE,105));left(page,filters);gap(page,20);
        prepareGrid(catalogProducts);left(page,catalogProducts);gap(page,16);page.add(Box.createVerticalGlue());return Theme.scroll(page);
    }
    private void fieldInRow(JPanel p,GridBagConstraints c,String text,Component comp){
        c.gridy=0;p.add(Theme.muted(text),c);c.gridy=1;p.add(comp,c);c.gridx++;
    }
    private JScrollPane sell(){
        JPanel page=page();left(page,Theme.heading("Киім сату"));gap(page,5);left(page,Theme.muted("Жаңа хабарландыру жариялау үшін мәліметтерді толтырыңыз."));gap(page,18);
        saleForm=new ItemForm(categories,null,draft->{
            User seller=currentUser();if(seller==null){message("Алдымен пайдаланушы қосыңыз.");return;}
            saleForm.setBusy(true);
            if(!mutate(()->service.createItem(seller.id(),draft),id->{saleForm.setBusy(false);saleForm.clear();message("Хабарландыру жарияланды!");tabs.setSelectedIndex(MINE);refreshAll();},
                err->{saleForm.setBusy(false);showError(err);}))saleForm.setBusy(false);
        });
        saleForm.setMaximumSize(new Dimension(850,560));left(page,saleForm);page.add(Box.createVerticalGlue());return Theme.scroll(page);
    }
    private JScrollPane mine(){
        JPanel page=page();left(page,sectionHeader("Менің хабарландыруларым",mineCount));gap(page,5);
        left(page,Theme.muted("Өзіңіз жариялаған тауарларды өңдеңіз немесе өшіріңіз."));gap(page,12);
        JButton add=Theme.button("+ Жаңа хабарландыру",true);add.addActionListener(e->tabs.setSelectedIndex(SELL));left(page,add);gap(page,16);
        prepareGrid(mineProducts);left(page,mineProducts);page.add(Box.createVerticalGlue());return Theme.scroll(page);
    }
    private JScrollPane contact(){
        JPanel page=page();left(page,Theme.heading("Менің профилім"));gap(page,5);
        left(page,Theme.muted("Жеке мәліметтерді өңдеңіз. Тауардың ішінен сатушының байланысын көре аласыз."));gap(page,18);
        setupTable(userTable);JScrollPane table=new JScrollPane(userTable);table.setColumnHeaderView(userTable.getTableHeader());
        table.setBorder(new Theme.RoundedBorder(Theme.LINE,12));table.setPreferredSize(new Dimension(700,100));table.setMaximumSize(new Dimension(Integer.MAX_VALUE,110));left(page,table);gap(page,10);
        JPanel buttons=Theme.row();JButton edit=Theme.button("Профильді өңдеу",true),delete=Theme.button("Аккаунтты өшіру",false);
        edit.addActionListener(e->editUser());delete.addActionListener(e->deleteUser());buttons.add(edit);buttons.add(delete);left(page,buttons);
        gap(page,18);left(page,Theme.muted("Оқу платформасы: төлем тек виртуалды демо карта арқылы жасалады."));page.add(Box.createVerticalGlue());return Theme.scroll(page);
    }
    private JScrollPane purchasesPage(){
        JPanel page=page();left(page,Theme.heading("Менің сатып алуларым"));gap(page,5);
        left(page,Theme.muted("Сәтті төленген тауарлар осы жерде сақталады."));gap(page,18);
        setupTable(purchaseTable);JScrollPane purchaseScroll=new JScrollPane(purchaseTable);purchaseScroll.setColumnHeaderView(purchaseTable.getTableHeader());
        purchaseScroll.setBorder(new Theme.RoundedBorder(Theme.LINE,12));purchaseScroll.setPreferredSize(new Dimension(900,450));purchaseScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE,480));left(page,purchaseScroll);
        page.add(Box.createVerticalGlue());return Theme.scroll(page);
    }
    private JScrollPane stylistPage(){
        JPanel page=page();Theme.RoundedPanel banner=new Theme.RoundedPanel(Theme.PINK);banner.setLayout(new BorderLayout());
        banner.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(24,24,24,24)));
        JPanel intro=Theme.column();left(intro,Theme.label("Qaita Stylist",32,Font.BOLD,Theme.DARK_ROSE));gap(intro,7);
        left(intro,Theme.label("Өз бюджетіңізге сай дайын образ",21,Font.BOLD,Theme.INK));gap(intro,5);
        left(intro,Theme.muted("Өлшем мен стильді таңдаңыз: жүйе каталогтан сәйкес киім мен аяқ киім жинайды."));banner.add(intro,BorderLayout.CENTER);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE,145));left(page,banner);gap(page,15);
        Theme.RoundedPanel form=new Theme.RoundedPanel(Theme.WHITE);form.setLayout(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(14,18,14,18)));
        JTextField budget=new JTextField("30000",8);
        JComboBox<String> clothing=new JComboBox<>(new String[]{"XS","S","M","L","XL","XXL"});clothing.setSelectedItem("M");
        JComboBox<String> shoe=new JComboBox<>(new String[]{"35","36","37","38","39","40","41","42","43","44","45"});shoe.setSelectedItem("38");
        JComboBox<OutfitStyle> style=new JComboBox<>(OutfitStyle.values());
        JComboBox<String> city=new JComboBox<>();city.addItem("Барлық қала");cities.forEach(city::addItem);
        GridBagConstraints c=new GridBagConstraints();c.gridy=0;c.gridx=0;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(4,5,4,5);
        fieldInRow(form,c,"Бюджет (₸)",budget);fieldInRow(form,c,"Киім өлшемі",clothing);fieldInRow(form,c,"Аяқ киім өлшемі",shoe);
        fieldInRow(form,c,"Стиль",style);fieldInRow(form,c,"Қала",city);
        JButton find=Theme.button("Образ таңдау",true);c.gridy=1;c.gridx=5;c.weightx=0;form.add(find,c);
        form.setMaximumSize(new Dimension(Integer.MAX_VALUE,105));left(page,form);gap(page,16);
        JLabel result=Theme.label("Бюджетті енгізіп, образ таңдаңыз.",18,Font.BOLD,Theme.INK);result.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));left(page,result);gap(page,9);
        outfitAdd.setEnabled(false);outfitAdd.addActionListener(e->currentOutfit.ifPresent(o->addToCart(o.items(),true)));left(page,outfitAdd);gap(page,12);
        prepareGrid(outfitProducts);outfitProducts.setVisible(false);left(page,outfitProducts);page.add(Box.createVerticalGlue());
        find.addActionListener(e->{
            long version=++outfitVersion;
            currentOutfit=java.util.Optional.empty();outfitAdd.setEnabled(false);outfitProducts.removeAll();outfitProducts.setVisible(false);outfitProducts.revalidate();outfitProducts.repaint();
            int value;try{value=Integer.parseInt(budget.getText().strip().replace(" ",""));if(value<=0)throw new NumberFormatException();}
            catch(NumberFormatException ex){result.setText("Бюджетті дұрыс енгізіңіз.");return;}
            String cl=String.valueOf(clothing.getSelectedItem()),sh=String.valueOf(shoe.getSelectedItem()),loc=city.getSelectedIndex()==0?"":String.valueOf(city.getSelectedItem());
            OutfitStyle st=(OutfitStyle)style.getSelectedItem();long buyer=session.id();result.setText("Сәйкес комбинациялар ізделуде…");find.setEnabled(false);
            Async.run(()->stylist.recommend(buyer,value,cl,sh,st,loc),outfit->{
                find.setEnabled(true);if(version!=outfitVersion)return;currentOutfit=outfit;
                if(outfit.isEmpty()){result.setText("Сәйкес образ табылмады. Бюджетті, өлшемді немесе қаланы өзгертіңіз.");return;}
                Outfit o=outfit.get();result.setText(o.explanation()+" | "+Theme.money(o.total())+"  ·  Қалғаны: "+Theme.money(value-o.total()));
                outfitProducts.setVisible(true);fillGrid(outfitProducts,o.items(),false);if(page.getLayout() instanceof BoxLayout layout)layout.invalidateLayout(page);page.revalidate();page.repaint();outfitAdd.setEnabled(true);
            },err->{find.setEnabled(true);if(version==outfitVersion){result.setText("Іздеу қатесі");showError(err);}});
        });
        return Theme.scroll(page);
    }
    private JScrollPane cartPage(){
        JPanel page=page();left(page,sectionHeader("Менің себетім",cartCount));gap(page,5);
        left(page,Theme.muted("Таңдалған тауарларды тексеріп, оқу төлемін жасаңыз."));gap(page,18);
        Theme.RoundedPanel summary=new Theme.RoundedPanel(Theme.YELLOW);summary.setLayout(new BorderLayout(10,10));
        summary.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(16,20,16,20)));
        JPanel pricing=Theme.column();left(pricing,Theme.muted("Барлығы"));left(pricing,cartTotal);gap(pricing,5);left(pricing,walletLabel);
        summary.add(pricing,BorderLayout.WEST);
        JPanel buttons=Theme.row();JButton bind=Theme.button("Демо карта тіркеу",false);
        bind.addActionListener(e->bindCard());payButton.addActionListener(e->payCart());payButton.setEnabled(false);buttons.add(bind);buttons.add(payButton);
        summary.add(buttons,BorderLayout.EAST);summary.setMaximumSize(new Dimension(Integer.MAX_VALUE,115));left(page,summary);gap(page,8);
        left(page,Theme.muted("Виртуалды карта: нақты банктік деректер қажет емес, нақты ақша алынбайды."));gap(page,18);
        left(page,cartRows);page.add(Box.createVerticalGlue());return Theme.scroll(page);
    }
    private record CartView(List<Item> items,java.util.Optional<DemoCard> card){}
    private java.util.Optional<DemoCard> currentCard=java.util.Optional.empty();
    private void refreshCart(){
        long version=++cartVersion;long buyer=session.id();payButton.setEnabled(false);
        Async.run(()->new CartView(commerce.cart(buyer),commerce.card(buyer)),view->{
            if(version!=cartVersion)return;cartItems=view.items();currentCard=view.card();cartRows.removeAll();
            long total=cartItems.stream().mapToLong(Item::price).sum();
            cartCount.setText(cartItems.size()+" тауар");tabs.setTitleAt(CART,"Менің себетім ("+cartItems.size()+")");
            cartTotal.setText(java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("kk-KZ")).format(total)+" ₸");
            walletLabel.setText(currentCard.map(card->card.kind()+"  ·  Қалдық: "+Theme.money(card.balance())).orElse("Демо карта тіркелмеген"));
            if(cartItems.isEmpty()){
                JLabel empty=Theme.label("Себет бос. Каталогтан тауар таңдаңыз.",17,Font.PLAIN,Theme.MUTED);left(cartRows,empty);gap(cartRows,10);
                JButton go=Theme.button("Каталогқа өту",true);go.addActionListener(e->tabs.setSelectedIndex(CATALOG));left(cartRows,go);
            }
            for(Item i:cartItems){
                Theme.RoundedPanel row=new Theme.RoundedPanel(Theme.WHITE);row.setLayout(new BorderLayout(15,0));
                row.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,18),Theme.padding(12,12,12,12)));
                ProductPhoto photo=new ProductPhoto(i,112);photo.setPreferredSize(new Dimension(135,112));row.add(photo,BorderLayout.WEST);
                JPanel info=Theme.column();left(info,Theme.label(i.title(),17,Font.BOLD,Theme.INK));gap(info,5);
                left(info,Theme.muted(i.specification()+" · "+i.seller().city()));gap(info,5);left(info,Theme.label(Theme.money(i.price()),20,Font.BOLD,Theme.DARK_ROSE));
                if(i.status()!=Status.ACTIVE)left(info,Theme.label("Сатылып кеткен — себеттен өшіріңіз.",13,Font.BOLD,Theme.DARK_ROSE));
                row.add(info,BorderLayout.CENTER);JButton remove=Theme.button("Өшіру",false);
                remove.addActionListener(e->mutate(()->{commerce.remove(session.id(),i.id());return null;},v->refreshCart(),this::showError));JPanel controls=new JPanel(new GridBagLayout());controls.setOpaque(false);controls.add(remove);row.add(controls,BorderLayout.EAST);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE,138));left(cartRows,row);gap(cartRows,10);
            }
            cartRows.revalidate();cartRows.repaint();payButton.setEnabled(!cartItems.isEmpty()&&cartItems.stream().allMatch(i->i.status()==Status.ACTIVE));
        },err->{if(version==cartVersion)showError(err);});
    }
    private void addToCart(List<Item> items,boolean navigate){
        long buyer=session.id();List<Long> ids=items.stream().map(Item::id).toList();
        mutate(()->{commerce.add(buyer,ids);return null;},v->{refreshCart();if(navigate)tabs.setSelectedIndex(CART);message("Себетке қосылды!");},this::showError);
    }
    private void bindCard(){
        String[] options={"Qaita Demo 4242","Qaita Demo 5555"};
        Object selected=JOptionPane.showInputDialog(this,"Тек виртуалды оқу картасын таңдаңыз. Алғашқы қалдық: 250 000 ₸. Нақты карта деректері енгізілмейді.","Демо картаны тіркеу",JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
        if(selected==null)return;long buyer=session.id();
        mutate(()->commerce.bind(buyer,selected.toString()),card->{refreshCart();message("Демо карта тіркелді: "+card.kind());},this::showError);
    }
    private void payCart(){
        if(cartItems.isEmpty())return;
        if(currentCard.isEmpty()){message("Алдымен демо картаны тіркеңіз.");bindCard();return;}
        List<Item> snapshot=List.copyOf(cartItems);long total=snapshot.stream().mapToLong(Item::price).sum();
        if(total>currentCard.get().balance()){message("Демо картада қаражат жеткіліксіз.");return;}
        if(!confirm("Демо төлем: "+Theme.money((int)total)+". Виртуалды картадан ғана шегеріледі. Төлемді растау керек пе?"))return;
        long buyer=session.id();payButton.setEnabled(false);
        if(!mutate(()->commerce.checkout(buyer,snapshot),receipt->{
            refreshAll();message("Төлем сәтті! Тапсырыс №"+receipt.id()+" · "+receipt.itemCount()+" тауар. Шегерілді: "+Theme.money(receipt.amount())+". Қалдық: "+Theme.money(receipt.remainingBalance()));tabs.setSelectedIndex(PURCHASES);
        },err->{refreshCart();showError(err);}))payButton.setEnabled(true);
    }
    private static DefaultTableModel model(String... columns){return new DefaultTableModel(columns,0){@Override public boolean isCellEditable(int r,int c){return false;}};}
    private void setupTable(JTable t){t.setRowHeight(32);t.getTableHeader().setBackground(Theme.YELLOW);t.setFillsViewportHeight(true);t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.getTableHeader().setFont(t.getFont().deriveFont(Font.BOLD));}
    private void queueSearch(){if(searchDelay!=null)searchDelay.restart();}
    private void prepareGrid(JPanel p){p.setOpaque(false);p.setLayout(new GridLayout(0,3,14,14));}
    private void fillGrid(JPanel grid,List<Item> items,boolean mine){
        grid.removeAll();
        if(items.isEmpty()){
            grid.setLayout(new BorderLayout());JLabel empty=Theme.label("Хабарландыру табылмады",17,Font.PLAIN,Theme.MUTED);empty.setHorizontalAlignment(SwingConstants.CENTER);grid.add(empty,BorderLayout.CENTER);
            grid.setPreferredSize(new Dimension(850,140));grid.setMaximumSize(new Dimension(Integer.MAX_VALUE,140));
        }else{
            int columns=grid==outfitProducts?4:3;grid.setLayout(new GridLayout(0,columns,14,14));
            for(Item item:items)grid.add(card(item,mine));
            int rows=(items.size()+columns-1)/columns;grid.setPreferredSize(new Dimension(950,rows*340+(rows-1)*14));grid.setMaximumSize(new Dimension(Integer.MAX_VALUE,rows*340+(rows-1)*14));
            // Бос ұяшықтар соңғы қатарды біркелкі сақтайды.
            for(int n=items.size();n<rows*columns;n++){JPanel empty=new JPanel();empty.setOpaque(false);grid.add(empty);}
        }
        grid.revalidate();grid.repaint();if(grid.getParent()!=null&&grid.getParent().getLayout() instanceof BoxLayout layout){layout.invalidateLayout(grid.getParent());grid.getParent().revalidate();}
    }
    private JPanel card(Item item,boolean mine){
        Theme.RoundedPanel card=new Theme.RoundedPanel(Theme.WHITE);card.setLayout(new BorderLayout(0,8));
        card.setBorder(BorderFactory.createCompoundBorder(new Theme.RoundedBorder(Theme.LINE,22),Theme.padding(11,11,12,11)));
        card.add(new ProductPhoto(item,180),BorderLayout.CENTER);
        JPanel info=Theme.column();left(info,Theme.muted(item.category().name()+"  ·  "+(mine?item.status():item.details().condition())));
        gap(info,4);JLabel title=Theme.label(item.title(),16,Font.BOLD,Theme.INK);title.setToolTipText(item.title());left(info,title);
        gap(info,3);left(info,Theme.label(Theme.money(item.price()),21,Font.BOLD,Theme.DARK_ROSE));
        gap(info,3);left(info,Theme.muted(item.details().size()+"  ·  "+item.seller().city()));gap(info,8);
        JPanel actions=Theme.row();JButton detail=Theme.button(mine?"Көру":"Толығырақ",!mine);detail.addActionListener(e->details(item));actions.add(detail);
        if(!mine&&item.status()==Status.ACTIVE&&item.seller().id()!=session.id()){JButton add=Theme.button("+ Себет",false);add.addActionListener(e->addToCart(List.of(item),false));actions.add(add);}
        if(mine&&item.status()==Status.ACTIVE){
            JButton edit=Theme.button("Өңдеу",false),del=Theme.button("Өшіру",false);
            edit.addActionListener(e->editItem(item));del.addActionListener(e->deleteItem(item));actions.add(edit);actions.add(del);
        }
        left(info,actions);card.add(info,BorderLayout.SOUTH);return card;
    }
    private void refreshAll(){refreshHome();refreshCatalog();refreshMine();refreshPurchases();refreshCart();}
    private void refreshHome(){
        long v=++homeVersion;homeCount.setText("Жүктелуде…");
        Async.run(()->service.catalog("",null,0,Integer.MAX_VALUE,CatalogSort.NEWEST).items(),items->{
            if(v!=homeVersion)return;homeCount.setText(items.size()+" тауар");fillGrid(homeProducts,items.stream().limit(6).toList(),false);
        },err->{if(v==homeVersion){homeCount.setText("Жүктеу қатесі");showError(err);}});
    }
    private void refreshCatalog(){
        long v=++catalogVersion;int min,max;
        try{min=minPrice.getText().isBlank()?0:Integer.parseInt(minPrice.getText().strip());max=maxPrice.getText().isBlank()?Integer.MAX_VALUE:Integer.parseInt(maxPrice.getText().strip());
            if(min<0||max<min)throw new NumberFormatException();
        }catch(NumberFormatException ex){catalogCount.setText("Баға аралығы дұрыс емес");return;}
        String query=search.getText();Object selected=filterCategory.getSelectedItem();Integer categoryId=selected instanceof Category cat?cat.id():null;
        CatalogSort order=(CatalogSort)sort.getSelectedItem();String city=cityFilter.getSelectedIndex()==0?"":String.valueOf(cityFilter.getSelectedItem());catalogCount.setText("Іздеу…");
        Async.run(()->service.catalog(query,categoryId,min,max,order).items().stream().filter(i->city.isBlank()||i.seller().city().equals(city)).toList(),items->{
            if(v!=catalogVersion)return;catalogCount.setText(items.size()+" тауар табылды");fillGrid(catalogProducts,items,false);
        },err->{if(v==catalogVersion){catalogCount.setText("Іздеу қатесі");showError(err);}});
    }
    private void refreshMine(){
        long v=++mineVersion;User u=currentUser();if(u==null){mineCount.setText("Профиль жоқ");fillGrid(mineProducts,List.of(),true);return;}
        mineCount.setText("Жүктелуде…");fillGrid(mineProducts,List.of(),true);
        Async.run(()->service.mine(u.id()),items->{if(v==mineVersion){mineCount.setText(items.size()+" хабарландыру");fillGrid(mineProducts,items,true);}},err->{if(v==mineVersion){mineCount.setText("Жүктеу қатесі");showError(err);}});
    }
    private void refreshPurchases(){
        long v=++purchaseVersion;User user=currentUser();purchaseModel.setRowCount(0);if(user==null)return;
        Async.run(()->service.purchases(user.id()),records->{if(v==purchaseVersion){for(Purchase p:records)purchaseModel.addRow(new Object[]{p.title(),p.seller(),Theme.money(p.amount()),p.purchasedAt()});}},
            err->{if(v==purchaseVersion)showError(err);});
    }
    private User currentUser(){return session;}
    private void refreshProfile(){
        profileLabel.setText(session.name()+" · "+session.city());
        userModel.setRowCount(0);userModel.addRow(new Object[]{session.name(),session.phone(),session.city()});
    }
    private void details(Item item){
        JPanel panel=new JPanel(new BorderLayout(16,10));panel.setPreferredSize(new Dimension(620,330));
        ProductPhoto photo=new ProductPhoto(item,315);photo.setPreferredSize(new Dimension(250,315));panel.add(photo,BorderLayout.WEST);
        JPanel desc=Theme.column();left(desc,Theme.label(item.title(),20,Font.BOLD,Theme.INK));gap(desc,7);
        left(desc,Theme.label(Theme.money(item.price()),25,Font.BOLD,Theme.DARK_ROSE));gap(desc,8);
        left(desc,Theme.muted(item.specification()));gap(desc,6);
        JTextArea text=new JTextArea(item.details().description());text.setEditable(false);text.setLineWrap(true);text.setWrapStyleWord(true);text.setOpaque(false);text.setRows(4);text.setFont(new Font("SansSerif",Font.PLAIN,14));
        JScrollPane textScroll=new JScrollPane(text);textScroll.setMaximumSize(new Dimension(360,105));left(desc,textScroll);gap(desc,8);
        left(desc,Theme.label("Сатушы: "+item.seller().name(),14,Font.BOLD,Theme.INK));left(desc,Theme.muted(item.seller().phone()+" · "+item.seller().city()));
        gap(desc,8);left(desc,Theme.muted("Мәртебесі: "+item.status()));panel.add(desc,BorderLayout.CENTER);
        User u=currentUser();boolean buy=u!=null&&u.id()!=item.seller().id()&&item.status()==Status.ACTIVE;
        Object[] options=buy?new Object[]{"Себетке қосу","Жабу"}:new Object[]{"Жабу"};
        int result=JOptionPane.showOptionDialog(this,panel,"Тауар туралы",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[options.length-1]);
        if(buy&&result==0)addToCart(List.of(item),false);
    }
    private void editItem(Item item){
        User owner=currentUser();if(owner==null||owner.id()!=item.seller().id()){message("Бұл хабарландыру сізге тиесілі емес.");return;}
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(this),"Хабарландыруды өңдеу",Dialog.ModalityType.APPLICATION_MODAL);
        ItemForm[] holder=new ItemForm[1];
        holder[0]=new ItemForm(categories,item,draft->{
            holder[0].setBusy(true);
            if(!mutate(()->{service.updateItem(item.id(),owner.id(),draft);return null;},ignored->{dialog.dispose();message("Өзгерістер сақталды.");refreshAll();},
                err->{holder[0].setBusy(false);showError(err);}))holder[0].setBusy(false);
        });
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);dialog.add(Theme.scroll(holder[0]));dialog.setSize(680,740);dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }
    private void deleteItem(Item item){
        User owner=currentUser();if(owner==null)return;
        if(confirm("«"+item.title()+"» хабарландыруын өшіресіз бе?"))
            mutate(()->{service.deleteItem(item.id(),owner.id());return null;},ignored->{message("Хабарландыру өшірілді.");refreshAll();},this::showError);
    }
    private void editUser(){
        JTextField name=new JTextField(session.name(),20),phone=new JTextField(session.phone(),20),city=new JTextField(session.city(),20);
        JPanel p=new JPanel(new GridLayout(0,1,4,4));p.add(new JLabel("Аты"));p.add(name);p.add(new JLabel("Телефон"));p.add(phone);p.add(new JLabel("Қала"));p.add(city);
        if(JOptionPane.showConfirmDialog(this,p,"Профильді өңдеу",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return;
        String n=name.getText(),ph=phone.getText(),ct=city.getText();long id=session.id();
        mutate(()->{service.updateUser(id,n,ph,ct);return new User(id,n.strip(),ph.strip(),ct.strip());},
            user->{session=user;refreshProfile();refreshAll();message("Профиль сақталды.");},this::showError);
    }
    private void deleteUser(){
        if(!confirm("Аккаунтты және сатылымдағы хабарландыруларды өшіресіз бе? Аяқталған мәмілелер болса, өшіруге рұқсат берілмейді."))return;
        long id=session.id();mutate(()->{service.deleteUser(id);return null;},ignored->{message("Аккаунт өшірілді.");logout.run();},this::showError);
    }
    private <T> boolean mutate(Callable<T> work,Consumer<T> ok,Consumer<Throwable> fail){
        if(mutating){message("Алдыңғы операция аяқталғанша күтіңіз.");return false;}
        mutating=true;logoutButton.setEnabled(false);status.setText("Сақталуда…");
        Async.run(work,value->{mutating=false;logoutButton.setEnabled(true);status.setText("Дайын");ok.accept(value);},
            err->{mutating=false;logoutButton.setEnabled(true);status.setText("Операция орындалмады");fail.accept(err);});return true;
    }
    private boolean confirm(String text){return JOptionPane.showConfirmDialog(this,text,"Растау",JOptionPane.YES_NO_OPTION,JOptionPane.QUESTION_MESSAGE)==JOptionPane.YES_OPTION;}
    private void message(String text){JOptionPane.showMessageDialog(this,text,"Qaita",JOptionPane.INFORMATION_MESSAGE);}
    private void showError(Throwable err){JOptionPane.showMessageDialog(this,err instanceof ValidationException||err instanceof DatabaseException?err.getMessage():"Күтпеген қате орын алды. Қайталап көріңіз.","Қате",JOptionPane.ERROR_MESSAGE);if(!(err instanceof ValidationException))err.printStackTrace();}
}
