package kz.qaita.infrastructure;
import kz.qaita.application.port.CommerceRepository;
import kz.qaita.domain.*;
import java.sql.*;
import java.util.*;
public final class JdbcCommerceRepository implements CommerceRepository {
    private final Database db;
    public JdbcCommerceRepository(Database db){this.db=db;}
    @Override public List<Long> cartIds(long buyer)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT listing_id FROM cart_items WHERE buyer_id=? ORDER BY added_at,listing_id")){
            p.setLong(1,buyer);try(ResultSet r=p.executeQuery()){List<Long> list=new ArrayList<>();while(r.next())list.add(r.getLong(1));return List.copyOf(list);}
        }catch(SQLException e){throw new DatabaseException("Себетті оқу мүмкін болмады.",e);}
    }
    @Override public void add(long buyer,List<Long> ids)throws DatabaseException,ValidationException{
        try(Connection c=db.open()){
            c.setAutoCommit(false);
            try{
                // BEGIN write lock before reading item state.
                for(long id:new LinkedHashSet<>(ids)){
                    try(PreparedStatement p=c.prepareStatement("""
                        INSERT OR IGNORE INTO cart_items(buyer_id,listing_id)
                        SELECT ?,id FROM listings WHERE id=? AND seller_id<>? AND status='ACTIVE'
                        """)){
                        p.setLong(1,buyer);p.setLong(2,id);p.setLong(3,buyer);p.executeUpdate();
                    }
                    try(PreparedStatement p=c.prepareStatement("SELECT 1 FROM cart_items c JOIN listings l ON l.id=c.listing_id WHERE c.buyer_id=? AND c.listing_id=? AND l.status='ACTIVE' AND l.seller_id<>?")){
                        p.setLong(1,buyer);p.setLong(2,id);p.setLong(3,buyer);
                        try(ResultSet r=p.executeQuery()){if(!r.next())throw new ValidationException("Тауар қолжетімсіз немесе сізге тиесілі.");}
                    }
                }
                c.commit();
            }catch(SQLException|ValidationException e){c.rollback();throw e;}
        }catch(SQLException e){throw new DatabaseException("Себетке қосу мүмкін болмады.",e);}
    }
    @Override public void remove(long buyer,long listingId)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("DELETE FROM cart_items WHERE buyer_id=? AND listing_id=?")){
            p.setLong(1,buyer);p.setLong(2,listingId);p.executeUpdate();
        }catch(SQLException e){throw new DatabaseException("Себеттен өшіру мүмкін болмады.",e);}
    }
    @Override public Optional<DemoCard> card(long buyer)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT card_kind,balance FROM demo_cards WHERE user_id=?")){
            p.setLong(1,buyer);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(new DemoCard(r.getString(1),r.getInt(2))):Optional.empty();}
        }catch(SQLException e){throw new DatabaseException("Демо картаны оқу мүмкін болмады.",e);}
    }
    @Override public DemoCard bind(long buyer,String kind)throws DatabaseException,ValidationException{
        if(!Set.of("Qaita Demo 4242","Qaita Demo 5555").contains(kind))throw new ValidationException("Тек оқу картасын таңдаңыз.");
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("""
            INSERT INTO demo_cards(user_id,card_kind,balance) VALUES(?,?,?)
            ON CONFLICT(user_id) DO UPDATE SET card_kind=excluded.card_kind
            """)){
            p.setLong(1,buyer);p.setString(2,kind);p.setInt(3,DemoCard.INITIAL_BALANCE);p.executeUpdate();return card(buyer).orElseThrow();
        }catch(SQLException e){throw new DatabaseException("Демо картаны тіркеу мүмкін болмады.",e);}
    }
    @Override public OrderReceipt checkout(long buyer,List<Long> expectedIds,int expectedTotal)throws DatabaseException,ValidationException{
        if(expectedIds.isEmpty()||expectedTotal<=0)throw new ValidationException("Себет бос.");
        try(Connection c=db.open()){
            c.setAutoCommit(false);
            try{
                // First write obtains SQLite write lock, avoiding two transactions reading the same available balance.
                try(PreparedStatement p=c.prepareStatement("UPDATE demo_cards SET balance=balance-? WHERE user_id=? AND balance>=?")){
                    p.setInt(1,expectedTotal);p.setLong(2,buyer);p.setInt(3,expectedTotal);
                    if(p.executeUpdate()!=1)throw new ValidationException("Демо карта тіркелмеген немесе қаражат жеткіліксіз.");
                }
                String kind;int balance;
                try(PreparedStatement p=c.prepareStatement("SELECT card_kind,balance FROM demo_cards WHERE user_id=?")){
                    p.setLong(1,buyer);try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Card");kind=r.getString(1);balance=r.getInt(2);}
                }
                List<Long> ids=new ArrayList<>();long sum=0;
                try(PreparedStatement p=c.prepareStatement("SELECT l.id,l.price,l.status,l.seller_id FROM cart_items c JOIN listings l ON l.id=c.listing_id WHERE c.buyer_id=?")){
                    p.setLong(1,buyer);try(ResultSet r=p.executeQuery()){
                        while(r.next()){
                            if(!"ACTIVE".equals(r.getString("status"))||r.getLong("seller_id")==buyer)
                                throw new ValidationException("Кейбір тауар қолжетімсіз. Себетті жаңартыңыз.");
                            ids.add(r.getLong("id"));sum+=r.getInt("price");
                        }
                    }
                }
                if(!new HashSet<>(expectedIds).equals(new HashSet<>(ids))||sum!=expectedTotal)
                    throw new ValidationException("Себет немесе баға өзгерді. Қайта тексеріңіз.");
                long orderId;
                try(PreparedStatement p=c.prepareStatement("INSERT INTO checkout_orders(buyer_id,amount,card_kind) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                    p.setLong(1,buyer);p.setInt(2,expectedTotal);p.setString(3,kind);p.executeUpdate();
                    try(ResultSet r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("Order ID");orderId=r.getLong(1);}
                }
                for(long id:ids){
                    try(PreparedStatement p=c.prepareStatement("UPDATE listings SET status='SOLD' WHERE id=? AND status='ACTIVE' AND seller_id<>?")){
                        p.setLong(1,id);p.setLong(2,buyer);if(p.executeUpdate()!=1)throw new ValidationException("Тауар сатылып кеткен.");
                    }
                    long pid;
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO purchases(listing_id,buyer_id,amount) SELECT id,?,price FROM listings WHERE id=?",Statement.RETURN_GENERATED_KEYS)){
                        p.setLong(1,buyer);p.setLong(2,id);p.executeUpdate();
                        try(ResultSet r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("Purchase ID");pid=r.getLong(1);}
                    }
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO checkout_lines(order_id,purchase_id) VALUES(?,?)")){
                        p.setLong(1,orderId);p.setLong(2,pid);p.executeUpdate();
                    }
                }
                try(PreparedStatement p=c.prepareStatement("DELETE FROM cart_items WHERE buyer_id=?")){p.setLong(1,buyer);p.executeUpdate();}
                c.commit();return new OrderReceipt(orderId,expectedTotal,balance,ids.size());
            }catch(SQLException|ValidationException e){c.rollback();throw e;}
        }catch(SQLException e){throw new DatabaseException("Төлем аяқталмады. Қаражат сақталды.",e);}
    }
}
