package kr.hitel.ebook;
import java.util.*;
/** Internal routes only; no implicit Intent or external package fallback. */
public final class RouteTable {
    private final Map<String,Map<String,String>> routes = new LinkedHashMap<>();
    public void register(String module, String original, String linkedClass) {
        Objects.requireNonNull(module); Objects.requireNonNull(original); Objects.requireNonNull(linkedClass);
        Map<String,String> entries=routes.computeIfAbsent(module,k->new LinkedHashMap<>());
        if(entries.putIfAbsent(original,linkedClass)!=null) throw new IllegalStateException("Duplicate route "+module+":"+original);
    }
    public String resolve(String module,String original) {
        Map<String,String> entries=routes.get(module);
        if(entries==null || !entries.containsKey(original)) throw new IllegalStateException("Module not linked: "+module+":"+original);
        return entries.get(original);
    }
}
