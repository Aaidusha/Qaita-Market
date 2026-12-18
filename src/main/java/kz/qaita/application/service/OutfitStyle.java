package kz.qaita.application.service;
import java.util.List;
public enum OutfitStyle {
    EVERYDAY("Күнделікті",List.of("күнделікті","джинсы","кардиган","сөмке","кеды","кроссовка","сандал","жемпір")),
    CLASSIC("Классикалық",List.of("классикалық","пиджак","белдемше","лофер","туфли","жейде","тренч","шалбар")),
    SPORT("Спорттық",List.of("спорттық","кроссовка","кеды","джинсы","жемпір"));
    private final String name;
    private final List<String> words;
    OutfitStyle(String name,List<String> words){this.name=name;this.words=words;}
    public int score(String text){return words.stream().anyMatch(text::contains)?1:0;}
    @Override public String toString(){return name;}
}
