package kz.qaita.domain;

// Хабарландыру өз сипаттамасын құрады (композиция), сатушымен байланысты (ассоциация).
public abstract class Item {
    private final long id;
    private final User seller;
    private final Category category;
    private final String title;
    private final Details details;
    private final int price;
    private final Status status;
    private final String imageKey;
    private final byte[] image;
    private final String createdAt;

    protected Item(long id, User seller, Category category, String title, String description,
                   String size, Condition condition, int price, Status status, String imageKey,
                   byte[] image, String createdAt) {
        this.id = id; this.seller = seller; this.category = category; this.title = title;
        this.details = new Details(description, size, condition);
        this.price = price; this.status = status; this.imageKey = imageKey;
        this.image = image == null ? null : image.clone(); this.createdAt = createdAt;
    }

    public final class Details {
        private final String description, size;
        private final Condition condition;
        private Details(String description, String size, Condition condition) {
            this.description=description; this.size=size; this.condition=condition;
        }
        public String description(){ return description; }
        public String size(){ return size; }
        public Condition condition(){ return condition; }
    }

    public long id(){return id;} public User seller(){return seller;}
    public Category category(){return category;} public String title(){return title;}
    public Details details(){return details;} public int price(){return price;}
    public Status status(){return status;} public String imageKey(){return imageKey;}
    public byte[] image(){return image == null ? null : image.clone();}
    public String createdAt(){return createdAt;}
    public abstract String sizeLabel();
    public String specification(){ return sizeLabel() + ": " + details.size() + " · " + details.condition(); }
}
