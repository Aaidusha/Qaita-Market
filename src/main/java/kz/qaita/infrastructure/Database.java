package kz.qaita.infrastructure;
import kz.qaita.domain.DatabaseException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;

public final class Database {
    private final String url;
    public Database(Path path) {this.url="jdbc:sqlite:"+path.toAbsolutePath();}
    public Connection open() throws SQLException {
        Connection c=DriverManager.getConnection(url);
        try(Statement s=c.createStatement()){
            s.execute("PRAGMA foreign_keys=ON");
            s.execute("PRAGMA busy_timeout=5000");
            return c;
        } catch(SQLException e){c.close();throw e;}
    }
    public void initialize() throws DatabaseException {
        try(Connection c=open(); Statement s=c.createStatement()){
            s.execute("PRAGMA journal_mode=WAL");
            c.setAutoCommit(false);
            try {
                script(c,"/db/schema.sql");
                int version;
                try(ResultSet rs=s.executeQuery("PRAGMA user_version")){
                    version=rs.next()?rs.getInt(1):0;
                }
                if(version==0) script(c,"/db/seed.sql");
                if(version<2){
                    script(c,"/db/seed_v2.sql");
                    try(Statement ver=c.createStatement()){ver.execute("PRAGMA user_version=2");}
                }
                c.commit();
            } catch(SQLException | IOException e){c.rollback();throw e;}
        } catch(SQLException | IOException e){throw new DatabaseException("Дерекқорды іске қосу мүмкін болмады.",e);}
    }
    private void script(Connection c,String resource) throws SQLException,IOException {
        try(InputStream in=Database.class.getResourceAsStream(resource)){
            if(in==null) throw new FileNotFoundException(resource);
            String sql=new String(in.readAllBytes(),StandardCharsets.UTF_8);
            try(Statement s=c.createStatement()){
                for(String part:sql.split(";")) if(!part.isBlank()) s.execute(part);
            }
        }
    }
    public static Database production() throws IOException {
        Path dir=Path.of(System.getProperty("user.home"),".qaita");
        Files.createDirectories(dir); return new Database(dir.resolve("market.sqlite"));
    }
}
