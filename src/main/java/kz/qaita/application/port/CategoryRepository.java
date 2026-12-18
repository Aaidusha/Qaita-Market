package kz.qaita.application.port;
import kz.qaita.domain.*;
import java.util.List;
public interface CategoryRepository {
    List<Category> findAll() throws DatabaseException;
}
