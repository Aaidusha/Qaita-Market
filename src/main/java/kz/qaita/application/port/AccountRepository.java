package kz.qaita.application.port;
import kz.qaita.domain.*;
import java.util.Optional;
public interface AccountRepository {
    record Credential(User user,String salt,String hash) {}
    Optional<Credential> findByLogin(String login) throws DatabaseException;
    User register(String login,String name,String phone,String city,String salt,String hash) throws DatabaseException,ValidationException;
}
