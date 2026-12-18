package kz.qaita.domain;
public record Category(int id, String code, String name) {
    @Override public String toString() { return name; }
}
