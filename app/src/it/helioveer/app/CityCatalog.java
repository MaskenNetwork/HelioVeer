package it.helioveer.app;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;
import org.json.*;

/** Text-only global lookup; optional minimal GeoNames catalog stays out of the APK. */
final class CityCatalog {
    interface Result {void done(List<CityRecord> records,int note);}
    private static CityCatalog instance;
    static synchronized CityCatalog get(Context c){if(instance==null)instance=new CityCatalog(c.getApplicationContext());return instance;}
    private final Context context;private final File file;private final Object lock=new Object();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService searches=Executors.newFixedThreadPool(2);
    volatile boolean downloading,cancelled;volatile Runnable observer;
    private int progressId;private Object[] progressArgs=new Object[0];
    private volatile HttpURLConnection transfer;
    CityCatalog(Context c){context=c;file=new File(c.getFilesDir(),"cities.sqlite");new File(c.getFilesDir(),"cities-download.zip").delete();SQLiteDatabase.deleteDatabase(new File(c.getFilesDir(),"cities-import.sqlite"));}
    boolean available(){return file.isFile();}
    boolean needsUpdate(){return available()&&context.getSharedPreferences("catalog",0).getInt("version",0)<OfflineNames.VERSION;}
    long bytes(){return file.length();}
    static String normalize(String s){return CityQuery.normalize(s);}
    synchronized String progress(){return progressId==0?"":AppLanguage.text(context,progressId,progressArgs);}
    private synchronized void update(int id,Object... args){progressId=id;progressArgs=args;main.post(()->{Runnable r=observer;if(r!=null)r.run();});}
    void search(String text,boolean offline,Result callback){
        searches.execute(()->{
            List<CityRecord> cities=new ArrayList<>();int note;
            try{
                if(offline){cities=local(text);note=R.string.results_offline;}
                else{cities=online(text);note=R.string.results_online;}
            }catch(Exception e){
                if(!offline&&available())try{cities=local(text);note=R.string.results_fallback;}catch(Exception ignored){note=R.string.search_unavailable;}
                else note=offline?R.string.catalog_unavailable:R.string.network_unavailable;
            }
            List<CityRecord> result=cities;int message=note;
            main.post(()->callback.done(result,message));
        });
    }
    List<CityRecord> online(String query)throws Exception{
        CityQuery search=CityQuery.parse(query);
        String url="https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(search.name,"UTF-8")+"&count=25&language="+AppLanguage.locale(context).getLanguage()+"&format=json";
        if(!search.countryCode.isEmpty())url+="&countryCode="+search.countryCode;
        JSONArray rows=new JSONObject(new String(fetch(url,2*1024*1024),StandardCharsets.UTF_8)).optJSONArray("results");
        List<CityRecord> result=new ArrayList<>();
        if(rows!=null)for(int i=0;i<rows.length();i++){JSONObject j=rows.getJSONObject(i);
            try{result.add(new CityRecord(j.optString("id"),j.getString("name"),j.optString("admin1"),j.optString("country_code"),j.getString("timezone"),j.getDouble("latitude"),j.getDouble("longitude")));}
            catch(Exception ignored){}
        }
        return result;
    }
    List<CityRecord> local(String query)throws Exception{
        String[] parts=query.split(",",2);String prefix=normalize(parts[0].trim()),country="";
        if(parts.length>1){country=CityQuery.countryCode(parts[1]);
            if(country.isEmpty())return new ArrayList<>();
        }
        List<CityRecord> result=new ArrayList<>();
        synchronized(lock){
            if(!available())throw new IOException("No catalog");
            try(SQLiteDatabase db=SQLiteDatabase.openDatabase(file.getPath(),null,SQLiteDatabase.OPEN_READONLY)){
                OfflineNames.Query search=OfflineNames.query(prefix,country,db.getVersion()>=OfflineNames.VERSION);
                try(Cursor c=db.rawQuery(search.sql,search.args)){while(c.moveToNext()){
                    result.add(new CityRecord(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getDouble(5),c.getDouble(6)));
                }}
            }
        }
        return result;
    }
    private byte[] fetch(String url,int max)throws IOException{
        HttpURLConnection c=connection(url);
        try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[8192];int count,total=0;
            while((count=in.read(buffer))!=-1){total+=count;if(total>max)throw new IOException("Response too large");out.write(buffer,0,count);}return out.toByteArray();
        }finally{c.disconnect();}
    }
    private HttpURLConnection connection(String url)throws IOException{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent","HelioVeer/0.4.2");return c;
    }
    void cancel(){cancelled=true;HttpURLConnection c=transfer;if(c!=null)c.disconnect();update(R.string.cancelling);}
    void remove(){synchronized(lock){if(downloading)return;if(!SQLiteDatabase.deleteDatabase(file)&&file.exists())throw new IllegalStateException("Cannot remove catalog");}update(R.string.catalog_removed);}
    synchronized void download(){
        if(downloading)return;downloading=true;cancelled=false;update(R.string.download_preparing);
        new Thread(()->{
            File zip=new File(context.getFilesDir(),"cities-download.zip"),temp=new File(context.getFilesDir(),"cities-import.sqlite");
            SQLiteDatabase db=null;
            try{
                checkCancelled();Map<String,String> regions=new HashMap<>();
                for(String line:new String(fetch("https://download.geonames.org/export/dump/admin1CodesASCII.txt",1024*1024),StandardCharsets.UTF_8).split("\n")){
                    String[] f=line.split("\t");if(f.length>=2)regions.put(f[0],f[1]);
                }
                transfer=connection("https://download.geonames.org/export/dump/cities500.zip");MessageDigest sha=MessageDigest.getInstance("SHA-256");
                long total=0,lastUpdate=0;
                try(InputStream in=transfer.getInputStream();OutputStream out=new FileOutputStream(zip)){
                    byte[] buffer=new byte[32768];int n;
                    while((n=in.read(buffer))!=-1){checkCancelled();total+=n;if(total>64*1024*1024)throw new IOException("Catalogo troppo grande");out.write(buffer,0,n);sha.update(buffer,0,n);
                        if(SystemClock.elapsedRealtime()-lastUpdate>300){lastUpdate=SystemClock.elapsedRealtime();update(R.string.download_progress,total/1000000.0);}}
                }finally{transfer.disconnect();transfer=null;}
                checkCancelled();SQLiteDatabase.deleteDatabase(temp);db=SQLiteDatabase.openOrCreateDatabase(temp,null);
                db.execSQL("CREATE TABLE cities(id INTEGER PRIMARY KEY,name TEXT,search TEXT,native TEXT,country TEXT,region TEXT,lat REAL,lon REAL,zone TEXT,population INTEGER)");
                db.execSQL("CREATE TABLE city_names(name TEXT NOT NULL,city_id INTEGER NOT NULL,PRIMARY KEY(name,city_id)) WITHOUT ROWID");
                SQLiteStatement insert=db.compileStatement("INSERT INTO cities VALUES (?,?,?,?,?,?,?,?,?,?)");
                SQLiteStatement alias=db.compileStatement("INSERT OR IGNORE INTO city_names VALUES (?,?)");
                int rows=0;long decoded=0;db.beginTransaction();
                try(ZipInputStream input=new ZipInputStream(new FileInputStream(zip))){ZipEntry entry;
                    while((entry=input.getNextEntry())!=null){if(!entry.getName().equals("cities500.txt"))continue;
                        BufferedReader reader=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8));String line;
                        while((line=reader.readLine())!=null){checkCancelled();decoded+=line.length();if(decoded>180*1024*1024||line.length()>65536)throw new IOException("Catalogo non valido");
                            String[] f=line.split("\t",-1);if(f.length!=19)throw new IOException("Formato catalogo non valido");
                            if(!f[6].equals("P"))continue;
                            try{java.time.ZoneId.of(f[17]);double lat=Double.parseDouble(f[4]),lon=Double.parseDouble(f[5]);
                                if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)continue;
                                insert.clearBindings();insert.bindLong(1,Long.parseLong(f[0]));insert.bindString(2,f[1]);insert.bindString(3,normalize(f[2]));insert.bindString(4,normalize(f[1]));
                                insert.bindString(5,f[8]);insert.bindString(6,regions.getOrDefault(f[8]+"."+f[10],""));insert.bindDouble(7,lat);insert.bindDouble(8,lon);insert.bindString(9,f[17]);insert.bindLong(10,Long.parseLong(f[14].isEmpty()?"0":f[14]));insert.executeInsert();
                                for(String name:OfflineNames.aliases(f[1],f[2],f[3])){alias.clearBindings();alias.bindString(1,name);alias.bindLong(2,Long.parseLong(f[0]));alias.executeInsert();}rows++;
                            }catch(IllegalArgumentException invalid){continue;}
                            if(rows%10000==0)update(R.string.catalog_import_progress,rows);
                        }
                    }
                }finally{insert.close();alias.close();}
                if(rows<100000)throw new IOException("Catalogo incompleto");
                db.setTransactionSuccessful();db.endTransaction();checkCancelled();update(R.string.catalog_indexing);
                db.execSQL("CREATE INDEX city_search ON cities(search)");db.execSQL("CREATE INDEX city_native ON cities(native)");
                db.setVersion(OfflineNames.VERSION);
                try(Cursor c=db.rawQuery("PRAGMA quick_check",null)){if(!c.moveToFirst()||!"ok".equals(c.getString(0)))throw new IOException("Verifica catalogo non riuscita");}
                db.close();db=null;checkCancelled();
                synchronized(lock){Files.move(temp.toPath(),file.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
                StringBuilder digest=new StringBuilder();for(byte b:sha.digest())digest.append(String.format(Locale.ROOT,"%02x",b&255));
                context.getSharedPreferences("catalog",0).edit().putInt("version",OfflineNames.VERSION).putInt("rows",rows).putLong("date",System.currentTimeMillis()).putString("sourceSha256",digest.toString()).apply();
                update(R.string.catalog_ready);
            }catch(Exception e){update(cancelled?R.string.download_cancelled:R.string.download_failed);}
            finally{
                if(db!=null){if(db.inTransaction())db.endTransaction();db.close();}
                if(transfer!=null){transfer.disconnect();transfer=null;}
                zip.delete();SQLiteDatabase.deleteDatabase(temp);downloading=false;
                main.post(()->{Runnable r=observer;if(r!=null)r.run();});
            }
        },"HelioVeer-catalog").start();
    }
    private void checkCancelled()throws IOException{if(cancelled)throw new IOException("Cancelled");}
}
