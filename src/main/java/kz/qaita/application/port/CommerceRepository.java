package kz.qaita.application.port;
import kz.qaita.domain.*;
import java.util.List;
import java.util.Optional;
public interface CommerceRepository {
    List<Long> cartIds(long buyer) throws DatabaseException;
    void add(long buyer,List<Long> listingIds) throws DatabaseException,ValidationException;
    void remove(long buyer,long listingId) throws DatabaseException;
    Optional<DemoCard> card(long buyer) throws DatabaseException;
    DemoCard bind(long buyer,String kind) throws DatabaseException,ValidationException;
    OrderReceipt checkout(long buyer,List<Long> expectedIds,int expectedTotal) throws DatabaseException,ValidationException;
}
