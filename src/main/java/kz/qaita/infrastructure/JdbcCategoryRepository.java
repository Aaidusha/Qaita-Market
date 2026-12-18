package kz.qaita.infrastructure;
import kz.qaita.domain.*;
import kz.qaita.application.port.CategoryRepository;
import java.sql.*;
import java.util.*;
public final class JdbcCategoryRepository implements CategoryRepository {
    private final Database db;
    public JdbcCategoryRepository(Database db){this.db=db;}
    @Override public List<Category> findAll() throws DatabaseException {
        try(Connection c=db.open(); PreparedStatement p=c.prepareStatement("SELECT id,code,name FROM categories ORDER BY id"); ResultSet r=p.executeQuery()){
            List<Category> result=new ArrayList<>();
            while(r.next())result.add(new Category(r.getInt("id"),r.getString("code"),r.getString("name")));
            return List.copyOf(result);
        }catch(SQLException e){throw new DatabaseException("Санаттарды оқу мүмкін болмады.",e);}
    }
}
