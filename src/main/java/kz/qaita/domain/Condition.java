package kz.qaita.domain;
public enum Condition {
    NEW("Жаңа"), GOOD("Өте жақсы"), USED("Қолданылған");
    private final String label;
    Condition(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
