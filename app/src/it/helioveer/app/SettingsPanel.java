package it.helioveer.app;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.widget.*;

/** Individual destinations reached from the navigation menu. */
final class SettingsPanel {
    private final MainActivity a;private final Ui u;
    private TextView accessibilityState,alarmState,locationState,backgroundState,catalogState;private Button download,remove;
    private ProgressBar catalogProgress;
    SettingsPanel(MainActivity a,LinearLayout body,String section){this.a=a;u=a.ui;
        if(section.equals("appearance"))appearance(body);
        else if(section.equals("catalog"))catalog(body);
        else if(section.equals("guide"))guide(body);
        else if(section.equals("about"))about(body);
        else configuration(body);
        u.space(body,16);update();
    }
    static String title(Context a,String section){
        switch(section){case "appearance":return a.getString(R.string.appearance);case "catalog":return a.getString(R.string.offline_catalog);case "guide":return a.getString(R.string.guide);case "about":return a.getString(R.string.about);default:return a.getString(R.string.configuration);}
    }
    private void appearance(LinearLayout body){
        u.add(body,a.getString(R.string.appearance_help),15,u.muted);
        String mode=Ui.appearance(a.co.store.config);
        LinearLayout card=u.card(body);RadioGroup choices=u.choices(card);
        String[] modes={AppearanceSettings.SYSTEM,AppearanceSettings.LIGHT,AppearanceSettings.DARK};
        String[] labels={a.getString(R.string.follow_phone),a.getString(R.string.light),a.getString(R.string.dark)};
        for(int i=0;i<modes.length;i++){
            final String value=modes[i];boolean selected=mode.equals(value);
            u.choice(choices,labels[i],selected,v->{
                if(value.equals(Ui.appearance(a.co.store.config)))return;
                if(!a.co.store.config.edit().putString("appearanceMode",value).commit()){a.toast(a.getString(R.string.appearance_save_failed));a.recreate();return;}
                a.recreate();
            });
        }
        u.space(body,14);u.add(body,a.getString(R.string.appearance_scope),13,u.muted);
    }
    private void configuration(LinearLayout body){
        u.add(body,a.getString(R.string.configuration_help),15,u.muted);
        LinearLayout accessibility=u.card(body);u.title(accessibility,a.getString(R.string.accessibility_service),18);
        accessibilityState=u.add(accessibility,"",13,u.muted);u.space(accessibility,8);u.add(accessibility,a.getString(R.string.accessibility_setup_help),14,u.muted);
        u.button(accessibility,a.getString(R.string.configure_accessibility),false,v->a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        LinearLayout alarms=u.card(body);u.title(alarms,a.getString(R.string.exact_alarms),18);
        alarmState=u.add(alarms,"",13,u.muted);u.space(alarms,8);u.add(alarms,a.getString(R.string.exact_setup_help),14,u.muted);
        u.button(alarms,a.getString(R.string.configure_exact),false,v->a.exactSettings());
        LinearLayout location=u.card(body);u.title(location,a.getString(R.string.phone_location),18);
        locationState=u.add(location,"",13,u.muted);u.space(location,8);u.add(location,a.getString(R.string.location_setup_help),14,u.muted);
        u.button(location,a.getString(R.string.use_phone_location),false,v->a.locate());
        u.divider(location);u.title(location,a.getString(R.string.background_location),16);backgroundState=u.add(location,"",13,u.muted);u.space(location,8);u.add(location,a.getString(R.string.background_location_help),14,u.muted);
        u.button(location,a.getString(R.string.open_settings),false,v->a.appSettings());
    }
    private void catalog(LinearLayout body){
        u.add(body,a.getString(R.string.catalog_help),15,u.muted);
        LinearLayout card=u.card(body);
        catalogState=u.add(card,"",14,u.ink);
        catalogState.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        catalogProgress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);catalogProgress.setIndeterminate(true);catalogProgress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(u.blue));catalogProgress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(catalogProgress,new LinearLayout.LayoutParams(-1,u.dp(12)));
        download=u.button(card,a.getString(R.string.download_catalog),true,v->{
            if(a.catalog.downloading){a.catalog.cancel();return;}
            new AlertDialog.Builder(a).setTitle(a.getString(R.string.offline_catalog)).setMessage(a.getString(R.string.catalog_download_confirm)).setPositiveButton(a.getString(R.string.download),(d,w)->a.catalog.download()).setNegativeButton(a.getString(R.string.cancel),null).show();
        });
        remove=u.destructiveButton(card,a.getString(R.string.remove_catalog),v->new AlertDialog.Builder(a).setTitle(a.getString(R.string.remove_catalog_title)).setMessage(a.getString(R.string.remove_catalog_message)).setPositiveButton(a.getString(R.string.remove),(d,w)->{try{a.catalog.remove();update();}catch(Exception e){a.toast(a.getString(R.string.remove_failed));}}).setNegativeButton(a.getString(R.string.cancel),null).show());
    }
    private void guide(LinearLayout body){
        LinearLayout city=u.card(body);u.title(city,a.getString(R.string.guide_location_title),18);u.add(city,a.getString(R.string.guide_location),14,u.muted);
        LinearLayout times=u.card(body);u.title(times,a.getString(R.string.guide_times_title),18);u.add(times,a.getString(R.string.guide_times),14,u.muted);
        u.space(times,8);u.add(times,a.getString(R.string.guide_preview),14,u.muted);
        LinearLayout automation=u.card(body);u.title(automation,a.getString(R.string.guide_automation_title),18);u.add(automation,a.getString(R.string.guide_automation),14,u.muted);
        u.button(body,a.getString(R.string.review_setup),false,v->a.startSetup());
    }
    private void about(LinearLayout body){
        LinearLayout card=u.card(body),heading=u.row(),brand=u.column();card.addView(heading,new LinearLayout.LayoutParams(-1,-2));
        heading.addView(brand,new LinearLayout.LayoutParams(0,-2,1));u.title(brand,"HelioVeer",23);u.add(brand,a.getString(R.string.tagline),16,u.ink);
        ImageView logo=new ImageView(a);logo.setImageResource(R.drawable.ic_helioveer);logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams logoSize=new LinearLayout.LayoutParams(u.dp(64),u.dp(64));logoSize.setMarginStart(u.dp(12));heading.addView(logo,logoSize);u.space(card,8);
        u.add(card,a.getString(R.string.about_description),14,u.muted);u.space(card,12);u.add(card,versionLabel(),12,u.muted);
        u.button(card,a.getString(R.string.github_repository)+" ↗",false,v->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/MaskenNetwork/HelioVeer"))));
        LinearLayout data=u.card(body);u.title(data,a.getString(R.string.geographic_data),17);u.add(data,a.getString(R.string.data_sources),13,u.muted);
        u.button(data,"Open-Meteo ↗",false,v->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/en/docs/geocoding-api"))));
        u.button(data,a.getString(R.string.geonames_license)+" ↗",false,v->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.geonames.org/"))));
        LinearLayout donation=u.card(body);u.title(donation,a.getString(R.string.donation),17);u.add(donation,a.getString(R.string.donation_help),14,u.muted);
        Button paypal=u.button(donation,a.getString(R.string.donate_paypal)+" ↗",false,v->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://paypal.me/maskennetwork"))));
        paypal.setBackground(u.surface(0xff0070ba,14,false));paypal.setTextColor(0xffffffff);
    }
    private String versionLabel(){
        String version="—";
        try{version=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        return a.getString(R.string.version,version);
    }
    void update(){
        if(accessibilityState!=null){
            boolean exact=Build.VERSION.SDK_INT<31||a.getSystemService(AlarmManager.class).canScheduleExactAlarms();
            accessibilityState.setText(a.getString(a.co.service!=null?R.string.accessibility_active:R.string.setup_required));
            alarmState.setText(a.getString(exact?R.string.exact_enabled:R.string.exact_recommended));
            locationState.setText(a.getString(a.co.location.permission()?R.string.location_enabled:R.string.location_optional));
            backgroundState.setText(a.getString(a.co.location.permission()&&a.co.location.background()?R.string.background_enabled:R.string.background_optional));
        }
        if(catalogState!=null){
            String state=a.catalog.progress();
            if(a.catalog.needsUpdate()&&!a.catalog.downloading&&state.isEmpty())state=a.getString(R.string.catalog_names_update);
            if(a.catalog.available())state+=(state.isEmpty()?"":"\n")+a.getString(R.string.catalog_storage,a.catalog.bytes()/1000000.0);
            String label=state.isEmpty()?a.getString(R.string.no_catalog):state;
            catalogState.setAccessibilityLiveRegion(a.catalog.downloading?View.ACCESSIBILITY_LIVE_REGION_NONE:View.ACCESSIBILITY_LIVE_REGION_POLITE);
            if(!label.contentEquals(catalogState.getText()))catalogState.setText(label);
            catalogProgress.setVisibility(a.catalog.downloading?View.VISIBLE:View.GONE);
            download.setText(a.catalog.downloading?a.getString(R.string.cancel_download):a.catalog.available()?a.getString(R.string.update_catalog):a.getString(R.string.download_catalog));
            remove.setVisibility(a.catalog.available()?View.VISIBLE:View.GONE);u.enabled(remove,!a.catalog.downloading);
        }
    }
}
