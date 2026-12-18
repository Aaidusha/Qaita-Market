package kz.qaita.domain;
public final class ClothingItem extends Item {
    public ClothingItem(long id, User seller, Category category, String title, String description,
                  String size, Condition condition, int price, Status status, String imageKey,
                  byte[] image, String createdAt) {
        super(id,seller,category,title,description,size,condition,price,status,imageKey,image,createdAt);
    }
    @Override public String sizeLabel() { return "Киім өлшемі"; }
}
