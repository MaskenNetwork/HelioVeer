package it.helioveer.app;

import java.util.*;

/** Indexed name variants from the existing GeoNames cities file. */
final class OfflineNames {
    static final int VERSION=2;
    static Set<String> aliases(String name,String ascii,String alternatives){
        Set<String> result=new LinkedHashSet<>();
        add(result,name);add(result,ascii);
        for(String variant:alternatives.split(","))add(result,variant);
        return result;
    }
    private static void add(Set<String> result,String value){
        String clean=value.trim();
        if(!clean.isEmpty()&&clean.length()<=400)result.add(CityQuery.normalize(clean));
    }
    static final class Query {
        final String sql;final String[] args;
        Query(String sql,String[] args){this.sql=sql;this.args=args;}
    }
    static Query query(String text,String country,boolean enriched){
        String prefix=CityQuery.normalize(text.trim()),end=prefix+"\uffff";
        String columns="SELECT id,name,region,country,zone,lat,lon FROM cities WHERE ";
        String sql=columns+(enriched?"id IN (SELECT city_id FROM city_names WHERE name>=? AND name<?)":"((search>=? AND search<?) OR (native>=? AND native<?))");
        List<String> args=new ArrayList<>(Arrays.asList(prefix,end));
        if(!enriched)args.addAll(Arrays.asList(prefix,end));
        if(!country.isEmpty()){sql+=" AND country=?";args.add(country);}
        return new Query(sql+" ORDER BY population DESC,id ASC LIMIT 25",args.toArray(new String[0]));
    }
}
