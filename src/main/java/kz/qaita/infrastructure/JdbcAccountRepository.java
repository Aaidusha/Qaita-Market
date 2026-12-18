package kz.qaita.infrastructure;
import kz.qaita.application.port.AccountRepository;
import kz.qaita.domain.*;
import java.sql.*;
import java.util.Optional;
public final class JdbcAccountRepository implements AccountRepository {
    private final Database db;
    public JdbcAccountRepository(Database db){this.db=db;}
    @Override public Optional<Credential> findByLogin(String login)throws DatabaseException{
        try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT u.*, c.salt,c.password_hash FROM credentials c JOIN users u ON u.id=c.user_id WHERE c.login=?")){
            p.setString(1,login);try(ResultSet r=p.executeQuery()){
                return r.next()?Optional.of(new Credential(new User(r.getLong("id"),r.getString("name"),r.getString("phone"),r.getString("city")),r.getString("salt"),r.getString("password_hash"))):Optional.empty();
            }
        }catch(SQLException e){throw new DatabaseException("Кіру мүмкін болмады.",e);}
    }
    @Override public User register(String login,String name,String phone,String city,String salt,String hash)throws DatabaseException,ValidationException{
        try(Connection c=db.open()){
            c.setAutoCommit(false);
            try{
                long id;
                try(PreparedStatement p=c.prepareStatement("INSERT INTO users(name,phone,city) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                    p.setString(1,name);p.setString(2,phone);p.setString(3,city);p.executeUpdate();
                    try(ResultSet r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("ID");id=r.getLong(1);}
                }
                try(PreparedStatement p=c.prepareStatement("INSERT INTO credentials(user_id,login,salt,password_hash) VALUES(?,?,?,?)")){
                    p.setLong(1,id);p.setString(2,login);p.setString(3,salt);p.setString(4,hash);p.executeUpdate();
                }
                c.commit();return new User(id,name,phone,city);
            }catch(SQLException e){c.rollback();if(e.getErrorCode()==19)throw new ValidationException("Логин немесе телефон бұрын тіркелген.");throw e;}
        }catch(SQLException e){throw new DatabaseException("Тіркелу аяқталмады.",e);}
    }
}
