package kz.qaita.domain;
public record User(long id, String name, String phone, String city) {
    @Override public String toString() { return name + " · " + city; }
}
