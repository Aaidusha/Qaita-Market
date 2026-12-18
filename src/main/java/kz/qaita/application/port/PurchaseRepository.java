package kz.qaita.application.port;
import kz.qaita.domain.*;
import java.util.List;
public interface PurchaseRepository {
    void purchase(long buyerId, long itemId) throws DatabaseException, ValidationException;
    List<Purchase> findByBuyer(long buyerId) throws DatabaseException;
}
