package kz.qaita.domain;
public record ItemDraft(int categoryId, String title, String description, String size,
                        Condition condition, int price, String imageKey, byte[] image) {
    public ItemDraft { image = image == null ? null : image.clone(); }
    @Override public byte[] image(){return image == null ? null : image.clone();}
}
