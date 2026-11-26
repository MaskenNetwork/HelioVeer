package it.helioveer.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import java.util.*;

final class LocationAccess {
    private final Coordinator co;private final LocationManager manager;
    private LocationListener listener;private long lastAttempt;private boolean resolving;
    private int messageId;
    String message(){return messageId==0?"":AppLanguage.text(co.context,messageId);}
    private final Runnable timeout=this::timedOut;
    private void timedOut(){stop();messageId=co.store.located()?R.string.using_last_location:R.string.location_unavailable;}
    LocationAccess(Coordinator c){co=c;manager=c.context.getSystemService(LocationManager.class);}
    boolean permission(){return co.context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    boolean background(){return Build.VERSION.SDK_INT<29||co.context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    void refresh(boolean userInitiated){
        if(!permission()||listener!=null)return;
        if(!userInitiated&&!background())return;
        if(!userInitiated&&SystemClock.elapsedRealtime()-lastAttempt<300000)return;
        lastAttempt=SystemClock.elapsedRealtime();
        try{
            List<String> providers=manager.getProviders(true);Location latest=null;
            for(String p:providers){Location l=manager.getLastKnownLocation(p);if(l!=null&&(latest==null||l.getTime()>latest.getTime()))latest=l;}
            if(latest!=null)save(latest,userInitiated);
            listener=new LocationListener(){
                public void onLocationChanged(Location l){save(l,true);if(userInitiated)stop();}
                public void onStatusChanged(String p,int s,Bundle b){}
                public void onProviderEnabled(String p){}
                public void onProviderDisabled(String p){}
            };
            boolean subscribed=false;
            for(String p:new String[]{LocationManager.NETWORK_PROVIDER,LocationManager.GPS_PROVIDER})if(providers.contains(p)){
                manager.requestLocationUpdates(p,300000,10000,listener,Looper.getMainLooper());subscribed=true;
            }
            messageId=subscribed?R.string.finding_location:R.string.enable_location_or_city;
            if(!subscribed)stop();else if(userInitiated)co.handler.postDelayed(timeout,20000);
        }catch(SecurityException|IllegalArgumentException e){stop();messageId=R.string.location_unavailable;co.store.log("LOCATION_UNAVAILABLE",e.getClass().getSimpleName());}
    }
    private void save(Location l,boolean explicitlyRequested){
        if(!Double.isFinite(l.getLatitude())||!Double.isFinite(l.getLongitude()))return;
        long previous=co.store.config.getLong("gpsTime",0);
        if(!explicitlyRequested&&l.getTime()<=previous)return;
        boolean moved=!co.store.config.contains("gpsLat")||Math.abs(l.getLatitude()-Double.parseDouble(co.store.config.getString("gpsLat","0")))>.05
            ||Math.abs(l.getLongitude()-Double.parseDouble(co.store.config.getString("gpsLon","0")))>.05;
        boolean wasCity="city".equals(co.store.config.getString("locationSource",""));
        android.content.SharedPreferences.Editor e=co.store.config.edit().putString("gpsLat",Double.toString(l.getLatitude())).putString("gpsLon",Double.toString(l.getLongitude()))
            .putLong("gpsTime",l.getTime()).putString("lat",Double.toString(l.getLatitude())).putString("lon",Double.toString(l.getLongitude()))
            .putLong("locationTime",l.getTime()).putString("locationSource","gps");
        if(moved||wasCity||co.store.genericCityName())e.remove("cityName").putString("cityRegion","");
        e.apply();messageId=0;co.handler.post(co::changed);
        if(moved||wasCity||co.store.genericCityName()||!AppLanguage.locale(co.context).getLanguage().equals(co.store.config.getString("gpsNameLanguage","")))resolveName(l);
    }
    private void resolveName(Location location){
        if(resolving||!Geocoder.isPresent())return;resolving=true;
        double lat=location.getLatitude(),lon=location.getLongitude();Locale language=AppLanguage.locale(co.context);
        new Thread(()->{
            String name=null,region="";
            try{List<Address> list=new Geocoder(co.context,language).getFromLocation(lat,lon,1);
                if(list!=null&&!list.isEmpty()){Address a=list.get(0);name=a.getLocality();if(name==null)name=a.getSubAdminArea();if(name==null)name=a.getAdminArea();region=a.getCountryName()==null?"":a.getCountryName();}
            }catch(Exception ignored){}
            final String city=name,nation=region;
            co.handler.post(()->{resolving=false;
                if(city!=null&&language.equals(AppLanguage.locale(co.context))&&"gps".equals(co.store.config.getString("locationSource",""))&&co.store.located()
                    &&Math.abs(co.store.lat()-lat)<.1&&Math.abs(co.store.lon()-lon)<.1)
                    co.store.config.edit().putString("cityName",city).putString("cityRegion",nation).putString("gpsNameLanguage",language.getLanguage()).apply();
            });
        },"HelioVeer-city-label").start();
    }
    void stop(){if(listener!=null){try{manager.removeUpdates(listener);}catch(Exception ignored){}listener=null;}co.handler.removeCallbacks(timeout);}
}
