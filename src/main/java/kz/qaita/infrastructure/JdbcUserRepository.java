package kz.qaita.infrastructure;
import kz.qaita.domain.*;
import kz.qaita.application.port.UserRepository;
import java.sql.*;
import java.util.*;
public final class JdbcUserRepository implements UserRepository {
    private final Database db;
    public JdbcUserRepository(Database db){this.db=db;}
    private User map(ResultSet r)throws SQLException{return new User(r.getLong("id"),r.getString("name"),r.getString("phone"),r.getString("city"));}
    @Override public List<User> findAll()throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT * FROM users ORDER BY id");ResultSet r=p.executeQuery()){
            List<User> out=new ArrayList<>();while(r.next())out.add(map(r));return List.copyOf(out);
        }catch(SQLException e){throw new DatabaseException("Пайдаланушыларды оқу мүмкін болмады.",e);}
    }
    @Override public Optional<User> findById(long id)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT * FROM users WHERE id=?")){
            p.setLong(1,id);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}
        }catch(SQLException e){throw new DatabaseException("Пайдаланушыны іздеу мүмкін болмады.",e);}
    }
    @Override public long create(String name,String phone,String city)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("INSERT INTO users(name,phone,city) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
            p.setString(1,name);p.setString(2,phone);p.setString(3,city);p.executeUpdate();
            try(ResultSet r=p.getGeneratedKeys()){if(r.next())return r.getLong(1);throw new SQLException("ID");}
        }catch(SQLException e){throw new DatabaseException("Пайдаланушыны қосу мүмкін болмады. Нөмір қайталанбауы тиіс.",e);}
    }
    @Override public boolean update(long id,String name,String phone,String city)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("UPDATE users SET name=?,phone=?,city=? WHERE id=?")){
            p.setString(1,name);p.setString(2,phone);p.setString(3,city);p.setLong(4,id);return p.executeUpdate()==1;
        }catch(SQLException e){throw new DatabaseException("Пайдаланушыны өзгерту мүмкін болмады. Нөмір қайталанбауы тиіс.",e);}
    }
    @Override public boolean delete(long id)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("DELETE FROM users WHERE id=?")){
            p.setLong(1,id);return p.executeUpdate()==1;
        }catch(SQLException e){throw new DatabaseException("Пайдаланушыны өшіру мүмкін болмады. Аяқталған мәмілелер сақталуы тиіс.",e);}
    }
}
