package kz.qaita.application.port;
import kz.qaita.domain.*;
import java.util.List;
import java.util.Optional;
public interface UserRepository {
    List<User> findAll() throws DatabaseException;
    Optional<User> findById(long id) throws DatabaseException;
    long create(String name, String phone, String city) throws DatabaseException;
    boolean update(long id, String name, String phone, String city) throws DatabaseException;
    boolean delete(long id) throws DatabaseException;
}
