package kz.qaita.application.service;
import kz.qaita.domain.*;
import java.util.*;
import java.util.stream.*;
public final class OutfitService {
    private final MarketService market;
    public OutfitService(MarketService market){this.market=market;}
    private enum Role {TOP,BOTTOM,DRESS,SHOE,ACCESSORY,OTHER}
    private static String text(Item i){return (i.title()+" "+i.details().description()).toLowerCase(Locale.ROOT);}
    private static boolean includes(String t,String... words){for(String w:words)if(t.contains(w))return true;return false;}
    private static Role role(Item i){
        return switch(i.category().code()){
            case "FOOTWEAR"->Role.SHOE;
            case "ACCESSORY"->Role.ACCESSORY;
            case "CLOTHING"->{
                String t=i.title().toLowerCase(Locale.ROOT);
                if(includes(t,"көйлек","платье","dress"))yield Role.DRESS;
                if(includes(t,"джинсы","шалбар","белдемше","юбка","брюки","skirt","jeans"))yield Role.BOTTOM;
                if(includes(t,"кардиган","пиджак","жейде","жемпір","кофта","футбол","тренч","жакет","свитер","рубаш"))yield Role.TOP;
                yield Role.OTHER;
            }
            default->Role.OTHER;
        };
    }
    public Optional<Outfit> recommend(long buyer,int budget,String clothingSize,String shoeSize,OutfitStyle style,String city)throws DatabaseException,ValidationException{
        if(budget<=0)throw new ValidationException("Бюджетті дұрыс енгізіңіз.");
        if(style==null||clothingSize.isBlank()||shoeSize.isBlank())throw new ValidationException("Өлшем мен стильді таңдаңыз.");
        List<Item> items=market.catalog("",null,0,budget,CatalogSort.CHEAPEST).items().stream()
                .filter(i->i.seller().id()!=buyer)
                .filter(i->city.isBlank()||city.equals(i.seller().city())).toList();
        Map<Role,List<Item>> groups=new EnumMap<>(Role.class);
        for(Item i:items){
            Role role=role(i);
            if(role==Role.OTHER)continue;
            if(role==Role.SHOE&&!i.details().size().equalsIgnoreCase(shoeSize))continue;
            if(role!=Role.SHOE&&role!=Role.ACCESSORY&&!i.details().size().equalsIgnoreCase(clothingSize))continue;
            groups.computeIfAbsent(role,k->new ArrayList<>()).add(i);
        }
        List<Item> tops=group(groups,Role.TOP),bottoms=group(groups,Role.BOTTOM),dresses=group(groups,Role.DRESS),shoes=group(groups,Role.SHOE),accessories=group(groups,Role.ACCESSORY);
        Candidate best=null;
        for(Item shoe:shoes){
            for(Item top:tops)for(Item bottom:bottoms){best=compare(best,List.of(top,bottom,shoe),accessories,budget,style);}
            for(Item dress:dresses)best=compare(best,List.of(dress,shoe),accessories,budget,style);
        }
        if(best==null)return Optional.empty();
        return Optional.of(new Outfit(best.items(),best.price(),style+" стиль · "+best.items().size()+" тауар · бюджетке сай · өлшемдер сәйкес"));
    }
    private static List<Item> group(Map<Role,List<Item>> g,Role r){return g.getOrDefault(r,List.of());}
    private record Candidate(List<Item> items,int price,int score){}
    private static Candidate compare(Candidate best,List<Item> base,List<Item> accessories,int budget,OutfitStyle style){
        best=choose(best,base,budget,style);
        for(Item accessory:accessories){List<Item> all=new ArrayList<>(base);all.add(accessory);best=choose(best,all,budget,style);}
        return best;
    }
    private static Candidate choose(Candidate best,List<Item> items,int budget,OutfitStyle style){
        long cost=items.stream().mapToLong(Item::price).sum();if(cost>budget)return best;
        // Matching style is the primary objective, more pieces secondary, lower total as tie breaker.
        int score=items.stream().mapToInt(i->style.score(text(i))).sum()*10+items.size();
        if(best==null||score>best.score()||(score==best.score()&&cost<best.price()))return new Candidate(List.copyOf(items),(int)cost,score);
        return best;
    }
}
