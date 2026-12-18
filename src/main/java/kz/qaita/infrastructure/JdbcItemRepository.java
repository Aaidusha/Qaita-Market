package kz.qaita.infrastructure;
import kz.qaita.domain.*;
import kz.qaita.application.port.ItemRepository;
import java.sql.*;
import java.util.*;

public final class JdbcItemRepository implements ItemRepository {
    private final Database db;
    private static final String SELECT="""
        SELECT l.*, u.name AS seller_name,u.phone AS seller_phone,u.city AS seller_city,
        c.code AS category_code,c.name AS category_name
        FROM listings l JOIN users u ON l.seller_id=u.id JOIN categories c ON l.category_id=c.id
        """;
    public JdbcItemRepository(Database db){this.db=db;}
    private Item map(ResultSet r)throws SQLException{
        User seller=new User(r.getLong("seller_id"),r.getString("seller_name"),r.getString("seller_phone"),r.getString("seller_city"));
        Category category=new Category(r.getInt("category_id"),r.getString("category_code"),r.getString("category_name"));
        return ItemFactory.create(r.getLong("id"),seller,category,r.getString("title"),r.getString("description"),
            r.getString("size"),Condition.valueOf(r.getString("item_condition")),r.getInt("price"),
            Status.valueOf(r.getString("status")),r.getString("image_key"),r.getBytes("image_data"),r.getString("created_at"));
    }
    @Override public List<Item> findAll()throws DatabaseException {
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement(SELECT+" ORDER BY l.id DESC");ResultSet r=p.executeQuery()){
            List<Item> out=new ArrayList<>();while(r.next())out.add(map(r));return List.copyOf(out);
        }catch(SQLException e){throw new DatabaseException("Хабарландыруларды оқу мүмкін болмады.",e);}
    }
    @Override public Optional<Item> findById(long id)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement(SELECT+" WHERE l.id=?")){
            p.setLong(1,id);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}
        }catch(SQLException e){throw new DatabaseException("Хабарландыруды іздеу мүмкін болмады.",e);}
    }
    private void bind(PreparedStatement p,ItemDraft d)throws SQLException{
        p.setInt(1,d.categoryId());p.setString(2,d.title().strip());p.setString(3,d.description().strip());
        p.setString(4,d.size().strip());p.setString(5,d.condition().name());p.setInt(6,d.price());
        p.setString(7,d.imageKey()==null?"":d.imageKey());p.setBytes(8,d.image());
    }
    @Override public long create(long sellerId,ItemDraft d)throws DatabaseException{
        String sql="INSERT INTO listings(category_id,title,description,size,item_condition,price,image_key,image_data,seller_id) VALUES(?,?,?,?,?,?,?,?,?)";
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            bind(p,d);p.setLong(9,sellerId);p.executeUpdate();
            try(ResultSet r=p.getGeneratedKeys()){if(r.next())return r.getLong(1);throw new SQLException("ID");}
        }catch(SQLException e){throw new DatabaseException("Хабарландыруды сақтау мүмкін болмады.",e);}
    }
    @Override public boolean update(long id,long sellerId,ItemDraft d)throws DatabaseException{
        String sql="UPDATE listings SET category_id=?,title=?,description=?,size=?,item_condition=?,price=?,image_key=?,image_data=? WHERE id=? AND seller_id=? AND status='ACTIVE'";
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement(sql)){
            bind(p,d);p.setLong(9,id);p.setLong(10,sellerId);return p.executeUpdate()==1;
        }catch(SQLException e){throw new DatabaseException("Хабарландыруды өзгерту мүмкін болмады.",e);}
    }
    @Override public boolean delete(long id,long sellerId)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("DELETE FROM listings WHERE id=? AND seller_id=? AND status='ACTIVE'")){
            p.setLong(1,id);p.setLong(2,sellerId);return p.executeUpdate()==1;
        }catch(SQLException e){throw new DatabaseException("Хабарландыруды өшіру мүмкін болмады.",e);}
    }
}
