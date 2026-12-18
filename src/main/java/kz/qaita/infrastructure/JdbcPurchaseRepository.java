package kz.qaita.infrastructure;
import kz.qaita.domain.*;
import kz.qaita.application.port.PurchaseRepository;
import java.sql.*;
import java.util.*;

public final class JdbcPurchaseRepository implements PurchaseRepository {
    private final Database db;
    public JdbcPurchaseRepository(Database db){this.db=db;}
    @Override public void purchase(long buyerId,long itemId)throws DatabaseException,ValidationException{
        try(Connection c=db.open()){
            c.setAutoCommit(false);
            try {
                // Бір шартты UPDATE жазбаны блоктайды: екі сатып алушының тек біреуі сәтті өтеді.
                try(PreparedStatement p=c.prepareStatement("""
                    UPDATE listings SET status='SOLD' WHERE id=? AND status='ACTIVE' AND seller_id<>?
                    AND EXISTS(SELECT 1 FROM users WHERE id=?)
                    """)){
                    p.setLong(1,itemId);p.setLong(2,buyerId);p.setLong(3,buyerId);
                    if(p.executeUpdate()!=1)throw new ValidationException("Тауар сатылған, табылмады немесе сізге тиесілі.");
                }
                try(PreparedStatement p=c.prepareStatement("""
                    INSERT INTO purchases(listing_id,buyer_id,amount) SELECT id,?,price FROM listings WHERE id=?
                    """)){
                    p.setLong(1,buyerId);p.setLong(2,itemId);
                    if(p.executeUpdate()!=1)throw new SQLException("Мәміле сақталмады");
                }
                c.commit();
            }catch(SQLException | ValidationException e){c.rollback();throw e;}
        }catch(SQLException e){throw new DatabaseException("Сатып алу аяқталмады. Қайта көріңіз.",e);}
    }
    @Override public List<Purchase> findByBuyer(long buyerId)throws DatabaseException{
        String sql="""
            SELECT p.id,p.listing_id,l.title,b.name AS buyer,s.name AS seller,p.amount,p.purchased_at
            FROM purchases p JOIN listings l ON l.id=p.listing_id
            JOIN users b ON b.id=p.buyer_id JOIN users s ON s.id=l.seller_id
            WHERE p.buyer_id=? ORDER BY p.id DESC
            """;
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement(sql)){
            p.setLong(1,buyerId);try(ResultSet r=p.executeQuery()){
                List<Purchase> out=new ArrayList<>();
                while(r.next())out.add(new Purchase(r.getLong("id"),r.getLong("listing_id"),r.getString("title"),r.getString("buyer"),r.getString("seller"),r.getInt("amount"),r.getString("purchased_at")));
                return List.copyOf(out);
            }
        }catch(SQLException e){throw new DatabaseException("Сатып алуларды оқу мүмкін болмады.",e);}
    }
}
