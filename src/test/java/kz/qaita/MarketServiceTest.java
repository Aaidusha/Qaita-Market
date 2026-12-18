package kz.qaita;
import kz.qaita.application.service.*;
import kz.qaita.domain.*;
import kz.qaita.infrastructure.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.sql.*;
import java.util.List;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class MarketServiceTest {
    @TempDir Path temp;
    Database database;
    MarketService service;
    @BeforeEach void setUp() throws Exception {
        database=new Database(temp.resolve("market.sqlite"));database.initialize();
        service=new MarketService(new JdbcItemRepository(database),new JdbcUserRepository(database),new JdbcCategoryRepository(database),new JdbcPurchaseRepository(database));
    }
    ItemDraft draft(String name,int price){return new ItemDraft(1,name,"Жақсы сапалы киім","M",Condition.GOOD,price,"",null);}
    @Test void seedAndIdempotence() throws Exception {
        assertEquals(13,service.users().size());assertEquals(3,service.categories().size());
        assertEquals(34,service.catalog("",null,0,Integer.MAX_VALUE,CatalogSort.NEWEST).items().size());
        database.initialize();assertEquals(13,service.users().size());
    }
    @Test void listingCrudAndPersistence() throws Exception {
        long id=service.createItem(1,draft("Жаңа жейде",5000));
        assertEquals("Жаңа жейде",service.item(id).title());
        service.updateItem(id,1,draft("Өзгерген жейде",6000));
        database.initialize();assertEquals(6000,service.item(id).price());
        assertTrue(service.mine(1).stream().anyMatch(i->i.id()==id));
        service.deleteItem(id,1);assertThrows(ValidationException.class,()->service.item(id));
    }
    @Test void profileCrud() throws Exception {
        long id=service.createUser("Айша","+7 700 111 22 33","Алматы");
        assertTrue(service.users().stream().anyMatch(u->u.id()==id));
        service.updateUser(id,"Айша Нұр","+7 700 111 22 33","Астана");
        assertEquals("Астана",service.users().stream().filter(u->u.id()==id).findFirst().orElseThrow().city());
        service.deleteUser(id);assertFalse(service.users().stream().anyMatch(u->u.id()==id));
    }
    @Test void cascadeActiveListings() throws Exception {
        long user=service.createUser("Айша","+7 700 111 22 33","Алматы");
        long item=service.createItem(user,draft("Жейде",1000));
        service.deleteUser(user);assertThrows(ValidationException.class,()->service.item(item));
    }
    @Test void searchFilterAndPolymorphism() throws Exception {
        List<Item> result=service.catalog("КРОССОВКА",2,10000,13000,CatalogSort.CHEAPEST).items();
        assertEquals(1,result.size());assertInstanceOf(FootwearItem.class,result.get(0));assertTrue(result.get(0).specification().contains("Аяқ киім өлшемі"));
        assertInstanceOf(AccessoryItem.class,service.item(5));assertInstanceOf(ClothingItem.class,service.item(1));
        List<Item> sorted=service.catalog("",null,0,Integer.MAX_VALUE,CatalogSort.CHEAPEST).items();
        for(int i=1;i<sorted.size();i++)assertTrue(sorted.get(i-1).price()<=sorted.get(i).price());
    }
    @Test void inputAndOwnershipErrors() throws Exception {
        assertThrows(ValidationException.class,()->service.createItem(1,draft("Жейде",-1)));
        assertThrows(ValidationException.class,()->service.createItem(1,draft("",1000)));
        assertThrows(ValidationException.class,()->service.createUser("А","abc",""));
        assertThrows(ValidationException.class,()->service.updateItem(1,1,draft("Жейде",1000)));
        assertThrows(ValidationException.class,()->service.deleteItem(1,1));
        assertThrows(ValidationException.class,()->service.purchase(2,1));
        assertThrows(DatabaseException.class,()->service.createUser("Басқа","+7 700 000 00 01","Алматы"));
        assertThrows(ValidationException.class,()->service.catalog("",null,100,10,CatalogSort.NEWEST));
    }
    @Test void purchaseTransaction() throws Exception {
        int price=service.item(1).price();service.purchase(1,1);
        assertEquals(Status.SOLD,service.item(1).status());assertEquals(price,service.purchases(1).get(0).amount());
        assertFalse(service.catalog("",null,0,Integer.MAX_VALUE,CatalogSort.NEWEST).items().stream().anyMatch(i->i.id()==1));
        assertThrows(ValidationException.class,()->service.purchase(3,1));
        assertThrows(ValidationException.class,()->service.deleteItem(1,2));
        assertThrows(DatabaseException.class,()->service.deleteUser(2));
    }
    @Test void concurrentBuyersOnlyOneWins() throws Exception {
        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try{
            Future<Boolean> a=pool.submit(()->{start.await();return buy(1);});
            Future<Boolean> b=pool.submit(()->{start.await();return buy(3);});
            start.countDown();assertNotEquals(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));
            assertEquals(1,service.purchases(1).size()+service.purchases(3).size());
        }finally{pool.shutdownNow();}
    }
    private boolean buy(long buyer)throws Exception{try{service.purchase(buyer,1);return true;}catch(ValidationException e){return false;}}
    @Test void foreignKeyEnabledAndRollback() throws Exception{
        try(Connection c=database.open();Statement s=c.createStatement();ResultSet r=s.executeQuery("PRAGMA foreign_keys")){assertTrue(r.next());assertEquals(1,r.getInt(1));}
        // Дерекқордың FK шектеуі арқылы транзакцияны әдейі бұзу.
        try(Connection c=database.open();Statement s=c.createStatement()){s.execute("CREATE TRIGGER reject_purchase BEFORE INSERT ON purchases BEGIN SELECT RAISE(ABORT,'test'); END");}
        assertThrows(DatabaseException.class,()->service.purchase(1,1));
        assertEquals(Status.ACTIVE,service.item(1).status());assertEquals(0,service.purchases(1).size());
    }
}
