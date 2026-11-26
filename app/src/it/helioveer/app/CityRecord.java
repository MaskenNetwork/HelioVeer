package it.helioveer.app;

import java.time.ZoneId;
import java.util.Locale;
import org.json.JSONObject;

final class CityRecord {
    final String name,region,country,zone,id; final double lat,lon;
    CityRecord(String id,String name,String region,String country,String zone,double lat,double lon) {
        if(name==null||name.trim().isEmpty()||!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)throw new IllegalArgumentException("Località non valida");
        ZoneId.of(zone);this.id=id;this.name=name;this.region=region;this.country=country;this.zone=zone;this.lat=lat;this.lon=lon;
    }
    String subtitle(android.content.Context context) {
        String nation=country.length()==2?new Locale("",country).getDisplayCountry(AppLanguage.locale(context)):country;
        return region.isEmpty()?nation:region+(nation.isEmpty()?"":" · "+nation);
    }
    String json() {
        try{return new JSONObject().put("id",id).put("name",name).put("region",region).put("country",country).put("zone",zone).put("lat",lat).put("lon",lon).toString();}
        catch(Exception e){throw new IllegalArgumentException(e);}
    }
    static CityRecord parse(String raw) {
        try{JSONObject j=new JSONObject(raw);return new CityRecord(j.optString("id"),j.getString("name"),j.optString("region"),j.optString("country"),j.getString("zone"),j.getDouble("lat"),j.getDouble("lon"));}
        catch(Exception e){return null;}
    }
}
