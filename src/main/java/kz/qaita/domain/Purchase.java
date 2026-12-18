package kz.qaita.domain;
public record Purchase(long id, long itemId, String title, String buyer, String seller,
                       int amount, String purchasedAt) {}
