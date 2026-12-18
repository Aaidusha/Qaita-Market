package kz.qaita.application.service;
import kz.qaita.application.port.CommerceRepository;
import kz.qaita.domain.*;
import java.util.*;
public final class CommerceService {
    private final CommerceRepository repository;
    private final MarketService market;
    public CommerceService(CommerceRepository repository,MarketService market){this.repository=repository;this.market=market;}
    public List<Item> cart(long buyer)throws DatabaseException{
        List<Item> items=new ArrayList<>();
        for(long id:repository.cartIds(buyer)){
            try{items.add(market.item(id));}catch(ValidationException ignored){/* Deleted row was cascaded. */}
        }
        return List.copyOf(items);
    }
    public void add(long buyer,List<Long> ids)throws DatabaseException,ValidationException{
        if(ids.isEmpty())throw new ValidationException("Тауар таңдаңыз.");repository.add(buyer,List.copyOf(ids));
    }
    public void remove(long buyer,long id)throws DatabaseException{repository.remove(buyer,id);}
    public Optional<DemoCard> card(long buyer)throws DatabaseException{return repository.card(buyer);}
    public DemoCard bind(long buyer,String kind)throws DatabaseException,ValidationException{return repository.bind(buyer,kind);}
    public OrderReceipt checkout(long buyer,List<Item> expected)throws DatabaseException,ValidationException{
        long total=expected.stream().mapToLong(Item::price).sum();
        if(total<=0||total>Integer.MAX_VALUE)throw new ValidationException("Төлем сомасы жарамсыз.");
        return repository.checkout(buyer,expected.stream().map(Item::id).toList(),(int)total);
    }
}
