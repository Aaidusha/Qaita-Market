package kz.qaita.application.service;
import java.util.*;
import java.util.stream.Collectors;
import kz.qaita.application.port.*;
import kz.qaita.domain.*;

public final class MarketService {
    private final ItemRepository items;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final PurchaseRepository purchases;
    private static final Set<String> CATEGORY_CODES = Set.of("CLOTHING","FOOTWEAR","ACCESSORY");
    public MarketService(ItemRepository items, UserRepository users, CategoryRepository categories, PurchaseRepository purchases) {
        this.items=items; this.users=users; this.categories=categories; this.purchases=purchases;
    }
    public List<Category> categories() throws DatabaseException { return categories.findAll(); }
    public List<User> users() throws DatabaseException {return users.findAll();}
    public Catalog catalog(String query, Integer categoryId, int min, int max, SortStrategy sort)
            throws DatabaseException, ValidationException {
        if(min<0 || max<min) throw new ValidationException("Баға аралығы дұрыс емес.");
        String q=query.strip().toLowerCase(Locale.ROOT);
        List<Item> result=items.findAll().stream().filter(i->i.status()==Status.ACTIVE)
            .filter(i->categoryId==null || i.category().id()==categoryId)
            .filter(i->i.price()>=min && i.price()<=max)
            .filter(i->(i.title()+" "+i.details().description()+" "+i.seller().city()).toLowerCase(Locale.ROOT).contains(q))
            .sorted(sort.comparator()).toList();
        return new Catalog(result);
    }
    public List<Item> mine(long userId) throws DatabaseException {
        return items.findAll().stream().filter(i->i.seller().id()==userId)
                .sorted(CatalogSort.NEWEST.comparator()).toList();
    }
    public Item item(long id) throws DatabaseException, ValidationException {
        return items.findById(id).orElseThrow(()->new ValidationException("Хабарландыру табылмады."));
    }
    private void validateDraft(ItemDraft d) throws ValidationException, DatabaseException {
        if(d==null || d.title()==null || d.title().strip().length()<2 || d.title().strip().length()>100)
            throw new ValidationException("Тауар атауы 2–100 таңба болуы керек.");
        if(d.description()==null || d.description().isBlank() || d.description().length()>2000)
            throw new ValidationException("Сипаттама міндетті (2000 таңбаға дейін).");
        if(d.size()==null || d.size().isBlank() || d.size().length()>40 || d.condition()==null)
            throw new ValidationException("Өлшем мен күйін дұрыс енгізіңіз.");
        if(d.price()<1 || d.price()>100_000_000) throw new ValidationException("Баға 1–100 000 000 ₸ аралығында болуы керек.");
        Map<Integer,Category> map=categories.findAll().stream().collect(Collectors.toMap(Category::id,c->c));
        Category category=map.get(d.categoryId());
        if(category==null || !CATEGORY_CODES.contains(category.code())) throw new ValidationException("Санатты таңдаңыз.");
        byte[] image=d.image();
        if(image!=null && image.length>5_000_000) throw new ValidationException("Фото 5 МБ-тан аспауы керек.");
    }
    public long createItem(long sellerId, ItemDraft d) throws DatabaseException, ValidationException {
        validateDraft(d);
        if(users.findById(sellerId).isEmpty()) throw new ValidationException("Пайдаланушы табылмады.");
        return items.create(sellerId,d);
    }
    public void updateItem(long id, long sellerId, ItemDraft d) throws DatabaseException, ValidationException {
        validateDraft(d);
        if(!items.update(id,sellerId,d)) throw new ValidationException("Тек өзіңіздің сатылымдағы хабарландыруыңызды өзгерте аласыз.");
    }
    public void deleteItem(long id,long sellerId) throws DatabaseException,ValidationException {
        if(!items.delete(id,sellerId)) throw new ValidationException("Тек өзіңіздің сатылымдағы хабарландыруыңызды өшіре аласыз.");
    }
    private void validateUser(String name,String phone,String city) throws ValidationException {
        if(name==null || name.strip().length()<2 || name.strip().length()>80) throw new ValidationException("Аты 2–80 таңба болуы керек.");
        if(phone==null || !phone.matches("[+0-9 ()-]{7,24}") || phone.replaceAll("[^0-9]","").length()<7)
            throw new ValidationException("Телефон нөмірін дұрыс енгізіңіз.");
        if(city==null || city.isBlank() || city.length()>80) throw new ValidationException("Қаланы енгізіңіз.");
    }
    public long createUser(String name,String phone,String city) throws DatabaseException,ValidationException {
        validateUser(name,phone,city); return users.create(name.strip(),phone.strip(),city.strip());
    }
    public void updateUser(long id,String name,String phone,String city) throws DatabaseException,ValidationException {
        validateUser(name,phone,city);
        if(!users.update(id,name.strip(),phone.strip(),city.strip())) throw new ValidationException("Пайдаланушы табылмады.");
    }
    public void deleteUser(long id) throws DatabaseException,ValidationException {
        if(!users.delete(id)) throw new ValidationException("Пайдаланушы табылмады.");
    }
    public void purchase(long buyerId,long itemId) throws DatabaseException,ValidationException {purchases.purchase(buyerId,itemId);}
    public List<Purchase> purchases(long buyerId) throws DatabaseException{return purchases.findByBuyer(buyerId);}
}
