package kz.qaita.domain;
import java.util.List;
public record Outfit(List<Item> items,int total,String explanation) {
    public Outfit {items=List.copyOf(items);}
}
