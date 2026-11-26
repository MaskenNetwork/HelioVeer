package it.helioveer.app;

import java.util.*;
import java.nio.charset.StandardCharsets;

public final class OfflineCatalogChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        if(args.length>0){
            OfflineNames.Query q=OfflineNames.query(args[0],args[1],Boolean.parseBoolean(args[2]));
            for(String part:concat(q.sql,q.args))System.out.println(Base64.getEncoder().encodeToString(part.getBytes(StandardCharsets.UTF_8)));
            return;
        }
        Set<String> names=OfflineNames.aliases("London","London","Londra,London,Londres, Londra ,");
        check(names.contains("londra")&&names.contains("london"),"Same city searchable in Italian and English");
        check(names.size()==3,"Aliases are trimmed and deduplicated");
        names=OfflineNames.aliases("München","Munchen","Munich,Monaco di Baviera");
        check(names.contains("munchen")&&names.contains("munich")&&names.contains("monaco di baviera"),"Native, ASCII and translated city names retained");
        check(OfflineNames.aliases("São Paulo","Sao Paulo","").size()==1,"Accent variants share one index entry");
        check(OfflineNames.aliases("","",",").isEmpty(),"Empty names do not enter the index");
        char[] oversized=new char[401];Arrays.fill(oversized,'x');
        check(OfflineNames.aliases("Rome","Rome",new String(oversized)).size()==1,"Oversized alias is discarded");
        Locale previous=Locale.getDefault();
        try{Locale.setDefault(new Locale("tr"));check(OfflineNames.aliases("ISTANBUL","Istanbul","").contains("istanbul"),"Index independent from phone locale");}finally{Locale.setDefault(previous);}
        System.out.println("PASS: "+checks+" offline name import checks");
    }
    private static List<String> concat(String sql,String[] args){List<String> parts=new ArrayList<>();parts.add(sql);parts.addAll(Arrays.asList(args));return parts;}
}
