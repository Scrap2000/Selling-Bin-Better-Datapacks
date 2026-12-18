package net.mcreator.sellingbinbetterdatapacks;
import java.util.*;
/** Explicit static checks of decoded configurations, never a sale or price mutation. */
final class ConfigChecks {
    private final List<String> errors=new ArrayList<>();
    void check(String field,Runnable check) {
        try { check.run(); } catch (RuntimeException ex) { errors.add(field+": "+ex.getMessage()); }
    }
    void expression(String field,String value) { if (!value.isEmpty()) check(field,()->MathEvaluator.validate(value,false)); }
    void condition(String field,String value) { check(field,()->MathEvaluator.validate(value,true)); }
    void priceMode(String mode) { check("mode",()->PriceMode.validate(mode)); }
    void selection(String mode,String aggregation) {
        check("match_mode",()->{ if (!Set.of("all","any","none","exact").contains(mode)) throw new IllegalArgumentException("Unknown match_mode: "+mode); });
        check("aggregation",()->{ if (!Set.of("first","sum","average","min","max").contains(aggregation)) throw new IllegalArgumentException("Unknown aggregation: "+aggregation); });
    }
    List<String> errors() { return List.copyOf(errors); }
}
