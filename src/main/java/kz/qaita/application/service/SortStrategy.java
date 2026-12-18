package kz.qaita.application.service;
import kz.qaita.domain.Item;
import java.util.Comparator;
public interface SortStrategy {
    Comparator<Item> comparator();
}
