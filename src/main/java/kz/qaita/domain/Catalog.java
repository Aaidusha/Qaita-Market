package kz.qaita.domain;
import java.util.List;

// Каталог хабарландыруларды біріктіреді, бірақ олардың өмірлік цикліне иелік етпейді (агрегация).
public final class Catalog {
    private final List<Item> items;
    public Catalog(List<Item> items){ this.items = List.copyOf(items); }
    public List<Item> items(){return items;}
}
