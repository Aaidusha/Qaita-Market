package kz.qaita.domain;
public record DemoCard(String kind,int balance) {
    public static final int INITIAL_BALANCE=250_000;
}
