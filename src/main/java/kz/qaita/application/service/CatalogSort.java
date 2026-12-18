package kz.qaita.application.service;
import kz.qaita.domain.Item;
import java.util.Comparator;
public enum CatalogSort implements SortStrategy {
    NEWEST("Жаңалары", Comparator.comparingLong(Item::id).reversed()),
    CHEAPEST("Алдымен арзан", Comparator.comparingInt(Item::price)),
    EXPENSIVE("Алдымен қымбат", Comparator.comparingInt(Item::price).reversed());
    private final String label;
    private final Comparator<Item> comparator;
    CatalogSort(String label, Comparator<Item> comparator){this.label=label;this.comparator=comparator;}
    @Override public Comparator<Item> comparator(){return comparator;}
    @Override public String toString(){return label;}
}
