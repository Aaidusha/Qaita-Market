package kz.qaita;
import kz.qaita.domain.*;
import kz.qaita.infrastructure.*;
import kz.qaita.application.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
class CommerceV2Test {
    @TempDir Path tmp;
    Database db;MarketService market;AccountService auth;CommerceService commerce;OutfitService stylist;
    @BeforeEach void init()throws Exception{
        db=new Database(tmp.resolve("test.sqlite"));db.initialize();
        market=new MarketService(new JdbcItemRepository(db),new JdbcUserRepository(db),new JdbcCategoryRepository(db),new JdbcPurchaseRepository(db));
        auth=new AccountService(new JdbcAccountRepository(db));commerce=new CommerceService(new JdbcCommerceRepository(db),market);stylist=new OutfitService(market);
    }
    @Test void loginRegisterAndHash()throws Exception{
        assertEquals(1,auth.login("aida","Qaita2026!".toCharArray()).id());
        assertThrows(ValidationException.class,()->auth.login("aida","wrong".toCharArray()));
        User registered=auth.register("newuser","strongpass".toCharArray(),"Айша","+7 701 123 45 67","Қызылорда");
        assertEquals(registered.id(),auth.login("newuser","strongpass".toCharArray()).id());
        assertThrows(ValidationException.class,()->auth.register("newuser","strongpass".toCharArray(),"Айша","+7 701 123 45 68","Қызылорда"));
        assertFalse(market.users().stream().anyMatch(u->u.phone().equals("+7 701 123 45 68")));
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT password_hash,salt FROM credentials WHERE user_id=?")){
            p.setLong(1,registered.id());try(ResultSet r=p.executeQuery()){assertTrue(r.next());assertNotEquals("strongpass",r.getString(1));assertFalse(r.getString(2).isBlank());}
        }
    }
    @Test void cartPersistsAndDeduplicates()throws Exception{
        commerce.add(1,List.of(1L,4L));commerce.add(1,List.of(1L));
        assertEquals(2,commerce.cart(1).size());db.initialize();
        assertEquals(2,commerce.cart(1).size());assertTrue(commerce.cart(3).isEmpty());
        commerce.remove(1,4);assertEquals(1,commerce.cart(1).size());
        assertThrows(ValidationException.class,()->commerce.add(1,List.of(3L)));
        assertThrows(ValidationException.class,()->commerce.add(1,List.of(4L,99999L)));assertEquals(1,commerce.cart(1).size());
    }
    @Test void simulatedPaymentAndHistory()throws Exception{
        commerce.add(1,List.of(1L,4L));List<Item> list=commerce.cart(1);
        assertThrows(ValidationException.class,()->commerce.checkout(1,list));
        assertEquals(2,commerce.cart(1).size());assertEquals(Status.ACTIVE,market.item(1).status());
        assertEquals(250000,commerce.bind(1,"Qaita Demo 4242").balance());
        OrderReceipt receipt=commerce.checkout(1,list);assertEquals(20500,receipt.amount());assertEquals(229500,receipt.remainingBalance());assertEquals(2,receipt.itemCount());
        assertTrue(commerce.cart(1).isEmpty());assertEquals(2,market.purchases(1).size());assertEquals(Status.SOLD,market.item(1).status());
        assertEquals(229500,commerce.bind(1,"Qaita Demo 5555").balance());assertThrows(ValidationException.class,()->commerce.checkout(1,list));
        assertEquals(229500,commerce.card(1).orElseThrow().balance());
    }
    @Test void stalePriceRollsBackEverything()throws Exception{
        commerce.bind(1,"Qaita Demo 4242");commerce.add(1,List.of(1L,4L));List<Item> old=commerce.cart(1);
        try(Connection c=db.open();Statement s=c.createStatement()){s.executeUpdate("UPDATE listings SET price=9000 WHERE id=1");}
        assertThrows(ValidationException.class,()->commerce.checkout(1,old));
        assertEquals(250000,commerce.card(1).orElseThrow().balance());assertEquals(Status.ACTIVE,market.item(1).status());
        assertTrue(market.purchases(1).isEmpty());assertEquals(2,commerce.cart(1).size());
    }
    @Test void concurrentCheckoutsOnlyOneCanPay()throws Exception{
        commerce.bind(1,"Qaita Demo 4242");commerce.bind(3,"Qaita Demo 4242");
        commerce.add(1,List.of(1L));commerce.add(3,List.of(1L));List<Item> x=commerce.cart(1),y=commerce.cart(3);
        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch latch=new CountDownLatch(1);
        try{
            Future<Boolean> a=pool.submit(()->{latch.await();try{commerce.checkout(1,x);return true;}catch(ValidationException e){return false;}});
            Future<Boolean> b=pool.submit(()->{latch.await();try{commerce.checkout(3,y);return true;}catch(ValidationException e){return false;}});
            latch.countDown();assertNotEquals(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));
            assertEquals(491500,commerce.card(1).orElseThrow().balance()+commerce.card(3).orElseThrow().balance());
        }finally{pool.shutdownNow();}
    }
    @Test void outfitMatchesBudgetSizesAndExcludesOwn()throws Exception{
        Outfit outfit=stylist.recommend(1,30000,"M","38",OutfitStyle.EVERYDAY,"").orElseThrow();
        assertTrue(outfit.total()<=30000);assertEquals(outfit.total(),outfit.items().stream().mapToInt(Item::price).sum());
        assertTrue(outfit.items().stream().anyMatch(i->i.category().code().equals("FOOTWEAR")&&i.details().size().equals("38")));
        assertTrue(outfit.items().stream().filter(i->i.category().code().equals("CLOTHING")).allMatch(i->i.details().size().equals("M")));
        assertTrue(outfit.items().stream().noneMatch(i->i.seller().id()==1));
        commerce.add(1,outfit.items().stream().map(Item::id).toList());assertEquals(outfit.items().size(),commerce.cart(1).size());
        assertTrue(stylist.recommend(1,100,"M","38",OutfitStyle.EVERYDAY,"").isEmpty());
    }
    @Test void migrationKeepsLegacyData()throws Exception{
        Path old=tmp.resolve("legacy.sqlite");Database legacy=new Database(old);
        try(Connection c=legacy.open();Statement st=c.createStatement()){
            for(String resource:List.of("/db/schema.sql","/db/seed.sql")){
                try(var in=Database.class.getResourceAsStream(resource)){
                    for(String sql:new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split(";"))if(!sql.isBlank())st.execute(sql);
                }
            }
            st.execute("PRAGMA user_version=1");st.execute("UPDATE listings SET title='Ескі хабарландыру' WHERE id=1");
        }
        legacy.initialize();legacy.initialize();
        try(Connection c=legacy.open();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT count(*) FROM listings")){assertTrue(r.next());assertEquals(34,r.getInt(1));}
        assertEquals("Ескі хабарландыру",new JdbcItemRepository(legacy).findById(1).orElseThrow().title());
    }
}
