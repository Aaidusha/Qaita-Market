package kz.qaita.application.port;
import kz.qaita.domain.*;
import java.util.List;
import java.util.Optional;
public interface ItemRepository {
    List<Item> findAll() throws DatabaseException;
    Optional<Item> findById(long id) throws DatabaseException;
    long create(long sellerId, ItemDraft draft) throws DatabaseException;
    boolean update(long id, long sellerId, ItemDraft draft) throws DatabaseException;
    boolean delete(long id, long sellerId) throws DatabaseException;
}
