package kz.qaita.domain;
public enum Status {
    ACTIVE("Сатылымда"), SOLD("Сатылды");
    private final String label;
    Status(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
