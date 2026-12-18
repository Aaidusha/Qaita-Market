package kz.qaita.domain;
import java.util.Map;
public final class ItemFactory {
    @FunctionalInterface
    private interface Creator {
        Item create(long id, User seller, Category category, String title, String description,
                    String size, Condition condition, int price, Status status, String key, byte[] image, String date);
    }
    private static final Map<String, Creator> CREATORS = Map.of(
        "CLOTHING", ClothingItem::new, "FOOTWEAR", FootwearItem::new, "ACCESSORY", AccessoryItem::new);
    private ItemFactory() {}
    public static Item create(long id, User seller, Category category, String title, String description,
            String size, Condition condition, int price, Status status, String key, byte[] image, String date) {
        Creator creator = CREATORS.get(category.code());
        if (creator == null) throw new IllegalArgumentException("Санат анықталмады");
        return creator.create(id,seller,category,title,description,size,condition,price,status,key,image,date);
    }
}
