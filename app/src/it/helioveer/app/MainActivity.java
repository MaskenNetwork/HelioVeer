package it.helioveer.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

public final class MainActivity extends Activity {
    Coordinator co;CityCatalog catalog;Ui ui;CityRecord draftCity;
    final Handler handler=new Handler(Looper.getMainLooper());
    final NavigationState navigation=new NavigationState();
    private final Bundle scrollPositions=new Bundle();
    int riseDraft,setDraft;
    private LinearLayout root,body;private ScrollView scroll;
    private Button city,save,setup;private Switch enabled;
    private TextView review,introStatus,saveHint;
    private TextView riseSolar,riseOffset,riseEffective,setSolar,setOffset,setEffective;
    private SolarView risePreview,setPreview;private SettingsPanel settings;private Dialog drawer;
    Dialog cityDialog;
    private boolean updating;private int resumeScroll;
    private final Runnable refresh=new Runnable(){public void run(){render();handler.postDelayed(this,1000);}};

    @Override protected void attachBaseContext(Context base){AppLanguage.initialize(base);super.attachBaseContext(AppLanguage.wrap(base));}
    @Override public void onCreate(Bundle state){
        boolean dark=Ui.isDark(this);
        setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::onBackPressed);
        co=Coordinator.get(this);catalog=CityCatalog.get(this);ui=new Ui(this,dark);
        riseDraft=ScheduleSettings.sliderOffset(co.store.config.getInt("riseOffset",0));setDraft=ScheduleSettings.sliderOffset(co.store.config.getInt("setOffset",0));
        if(!co.store.config.getBoolean("setupComplete",false)&&!co.store.config.contains("enabled"))navigation.startSetup();
        if(state!=null){riseDraft=state.getInt("rise",riseDraft);setDraft=state.getInt("set",setDraft);navigation.restore(state.getString("page",navigation.page),state.getInt("step",0),state.getString("setupOrigin","home"));draftCity=CityRecord.parse(state.getString("city",""));resumeScroll=state.getInt("scroll",0);Bundle saved=state.getBundle("scrollPositions");if(saved!=null)scrollPositions.putAll(saved);}
        build();
        if(state!=null&&state.getBoolean("menuOpen",false)&&navigation.showsMenu())handler.post(this::openMenu);
    }
    private boolean section(){return navigation.section();}
    void build(){
        settings=null;city=null;introStatus=null;root=ui.column();root.setBackgroundColor(ui.bg);
        root.setPadding(ui.dp(18),ui.dp(8),ui.dp(18),ui.dp(8));
        root.setOnApplyWindowInsetsListener((v,insets)->{root.setPadding(Math.max(ui.dp(18),insets.getSystemWindowInsetLeft()),insets.getSystemWindowInsetTop()+ui.dp(4),Math.max(ui.dp(18),insets.getSystemWindowInsetRight()),insets.getSystemWindowInsetBottom()+ui.dp(8));return insets;});
        getWindow().setStatusBarColor(ui.bg);getWindow().setNavigationBarColor(ui.bg);
        getWindow().getDecorView().setSystemUiVisibility(ui.dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        FrameLayout backdrop=new FrameLayout(this);backdrop.setBackgroundColor(ui.bg);
        backdrop.addView(root,new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,ui.dp(640)),-1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));setContentView(backdrop);buildBar();
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        body=ui.column();body.setPadding(0,ui.dp(4),0,ui.dp(4));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(section())settings=new SettingsPanel(this,body,navigation.sectionName());
        else if(navigation.setup())intro();else buildHome();
        if(resumeScroll>0){int y=resumeScroll;scroll.post(()->scroll.scrollTo(0,y));resumeScroll=0;}
        root.requestApplyInsets();render();
    }
    private void buildBar(){
        LinearLayout bar=ui.row();bar.setMinimumHeight(ui.dp(56));root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        if(navigation.showsBack())bar.addView(ui.icon(R.drawable.ic_back,getString(R.string.navigate_back),v->onBackPressed()),new LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)));
        String title=section()?SettingsPanel.title(this,navigation.sectionName()):navigation.setup()?getString(R.string.initial_setup):"HelioVeer";
        root.setAccessibilityPaneTitle(title);
        TextView brand=ui.title(bar,title,20);brand.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);brand.setPadding(navigation.showsBack()?ui.dp(4):0,ui.dp(8),ui.dp(12),ui.dp(8));brand.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        if(navigation.showsMenu())bar.addView(ui.icon(R.drawable.ic_menu,getString(R.string.menu_open),v->openMenu()),new LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)));
        else bar.addView(languageButton(),new LinearLayout.LayoutParams(ui.dp(52),ui.dp(48)));
    }
    private void openMenu(){
        if(drawer!=null&&drawer.isShowing())return;
        drawer=new Dialog(this);drawer.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel=ui.column();panel.setBackgroundColor(ui.card);panel.setPadding(ui.dp(16),ui.dp(8),ui.dp(16),ui.dp(16));
        panel.setOnApplyWindowInsetsListener((v,insets)->{panel.setPadding(ui.dp(16)+insets.getSystemWindowInsetLeft(),ui.dp(8)+insets.getSystemWindowInsetTop(),ui.dp(16)+insets.getSystemWindowInsetRight(),ui.dp(16)+insets.getSystemWindowInsetBottom());return insets;});
        LinearLayout heading=ui.row();heading.setMinimumHeight(ui.dp(56));panel.addView(heading);
        TextView brand=ui.title(heading,"HelioVeer",22);brand.setPadding(ui.dp(12),0,0,0);brand.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        heading.addView(ui.icon(R.drawable.ic_close,getString(R.string.menu_close),v->drawer.dismiss()),new LinearLayout.LayoutParams(ui.dp(48),ui.dp(48)));
        ScrollView contents=new ScrollView(this);contents.setVerticalScrollBarEnabled(false);LinearLayout entries=ui.column();contents.addView(entries);panel.addView(contents,new LinearLayout.LayoutParams(-1,0,1));
        String[] labels={getString(R.string.home),getString(R.string.appearance),getString(R.string.configuration_permissions),getString(R.string.offline_catalog),getString(R.string.guide),getString(R.string.about)};
        String[] destinations={"home","appearance","configuration","catalog","guide","about"};
        int[] icons={R.drawable.ic_home,R.drawable.ic_theme,R.drawable.ic_settings,R.drawable.ic_download,R.drawable.ic_help,R.drawable.ic_info};
        for(int i=0;i<labels.length;i++){
            if(i==1)ui.caption(entries,getString(R.string.menu_preferences));
            if(i==4){ui.divider(entries);ui.caption(entries,getString(R.string.menu_support));}
            final String destination=destinations[i];boolean active=destination.equals("home")?navigation.page.equals("home"):navigation.page.equals("section:"+destination);
            Button entry=ui.navigationItem(entries,labels[i],active,v->{drawer.dismiss();if(destination.equals("home"))home();else openSection(destination);});
            android.graphics.drawable.Drawable icon=getDrawable(icons[i]).mutate();icon.setTint(active?ui.blue:ui.muted);icon.setBounds(0,0,ui.dp(24),ui.dp(24));entry.setCompoundDrawablesRelative(icon,null,null,null);entry.setCompoundDrawablePadding(ui.dp(16));
            LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)entry.getLayoutParams();lp.topMargin=ui.dp(4);entry.setLayoutParams(lp);
            if(Build.VERSION.SDK_INT>=30)entry.setStateDescription(getString(active?R.string.selected:R.string.not_selected));
        }
        ui.divider(panel);LinearLayout language=ui.row();panel.addView(language);
        TextView languageLabel=ui.add(language,getString(R.string.language),14,ui.muted);languageLabel.setPadding(ui.dp(12),0,ui.dp(12),0);languageLabel.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        language.addView(languageButton(),new LinearLayout.LayoutParams(ui.dp(52),ui.dp(48)));
        drawer.setContentView(panel);drawer.setCanceledOnTouchOutside(true);drawer.setTitle(getString(R.string.menu_open));
        Window window=drawer.getWindow();window.setBackgroundDrawableResource(android.R.color.transparent);window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.4f);
        window.setGravity(Gravity.END|Gravity.TOP);window.setWindowAnimations(R.style.MenuAnimation);drawer.show();window.setLayout(Math.min(ui.dp(360),(int)(getResources().getDisplayMetrics().widthPixels*.9f)),-1);panel.requestApplyInsets();
    }
    private ImageButton languageButton(){
        String current=AppLanguage.choice(this),next=LanguageSettings.other(current);
        String currentName=getString(current.equals(LanguageSettings.ITALIAN)?R.string.language_italian:R.string.language_english);
        String action=getString(current.equals(LanguageSettings.ITALIAN)?R.string.switch_to_english:R.string.switch_to_italian);
        ImageButton flag=ui.icon(current.equals(LanguageSettings.ITALIAN)?R.drawable.flag_it:R.drawable.flag_en,currentName+". "+action,v->{
            try{
                if(!AppLanguage.select(this,next)){toast(getString(R.string.language_save_failed));return;}
                if(Build.VERSION.SDK_INT<33)recreate();
            }catch(Exception e){toast(getString(R.string.language_save_failed));}
        });
        flag.setImageTintList(null);flag.setScaleType(ImageView.ScaleType.FIT_CENTER);flag.setBackground(ui.surface(ui.buttonFill,14,true));flag.setTooltipText(action);
        if(Build.VERSION.SDK_INT>=30)flag.setStateDescription(currentName);
        return flag;
    }
    private void buildHome(){
        city=new Button(this);city.setAllCaps(false);city.setTextSize(26);city.setTypeface(Typeface.create("sans-serif-medium",0));city.setTextColor(ui.ink);
        city.setPadding(ui.dp(16),ui.dp(16),ui.dp(16),ui.dp(16));city.setBackground(ui.surface(ui.card,20,true));city.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);city.setMinHeight(ui.dp(88));city.setIncludeFontPadding(false);city.setOnClickListener(v->CityPicker.show(this));
        body.addView(city,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout automation=ui.card(body);enabled=ui.toggle(getString(R.string.automation),co.store.enabled());automation.addView(enabled,new LinearLayout.LayoutParams(-1,-2));ui.add(automation,getString(R.string.automation_help),13,ui.muted);
        enabled.setOnCheckedChangeListener((button,value)->{
            if(updating)return;
            if(value&&(!co.store.located()||co.service==null)){updating=true;enabled.setChecked(false);updating=false;
                if(!co.store.located())toast(draftCity!=null?getString(R.string.save_city_first):getString(R.string.choose_city_or_location));
                else new AlertDialog.Builder(this).setTitle(getString(R.string.complete_setup)).setMessage(getString(R.string.enable_service_message)).setPositiveButton(getString(R.string.open_settings),(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton(getString(R.string.not_now),null).show();return;}
            co.store.config.edit().putBoolean("enabled",value).commit();if(value)co.state.pending=true;co.store.save(co.state);co.changed();render();
        });
        setup=ui.button(automation,"",false,v->{if(!co.store.located())CityPicker.show(this);else openSettings();});
        review=ui.add(body,"",12,ui.muted);
        offsetCard(true);offsetCard(false);
        LinearLayout footer=actionArea();
        saveHint=ui.add(footer,getString(R.string.save_hint),12,ui.muted);
        save=ui.button(footer,getString(R.string.save),true,v->saveSettings());LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)save.getLayoutParams();lp.topMargin=ui.dp(5);save.setLayoutParams(lp);save.setContentDescription(getString(R.string.save_description));
    }
    private void offsetCard(boolean morning){
        LinearLayout card=ui.card(body);
        ui.title(card,morning?getString(R.string.sunrise):getString(R.string.sunset),18);
        TextView offset=ui.add(card,"",13,ui.muted);ui.space(card,8);
        TextView effect=ui.title(card,"",16),raw=ui.add(card,"",12,ui.muted);
        SolarView scene=new SolarView(this,ui.dark,morning);int sceneHeight=getResources().getConfiguration().screenHeightDp<780?46:58;
        card.addView(scene,new LinearLayout.LayoutParams(-1,ui.dp(sceneHeight)));
        LinearLayout legend=ui.row();card.addView(legend);TextView before=ui.text(morning?getString(R.string.maps_night):getString(R.string.maps_day),11,ui.muted),after=ui.text(morning?getString(R.string.maps_day):getString(R.string.maps_night),11,ui.muted);
        legend.addView(before,new LinearLayout.LayoutParams(0,-2,1));after.setGravity(Gravity.END);legend.addView(after,new LinearLayout.LayoutParams(0,-2,1));
        SeekBar slider=new SeekBar(this);slider.setMax(48);slider.setKeyProgressIncrement(1);slider.setProgress(((morning?riseDraft:setDraft)+120)/5);
        int tint=morning?(ui.dark?ui.accent:0xff997010):ui.blue;slider.setProgressTintList(ColorStateList.valueOf(tint));slider.setThumbTintList(ColorStateList.valueOf(tint));slider.setProgressBackgroundTintList(ColorStateList.valueOf(ui.line));
        slider.setContentDescription(morning?getString(R.string.sunrise_slider):getString(R.string.sunset_slider));card.addView(slider,new LinearLayout.LayoutParams(-1,ui.dp(48)));
        LinearLayout scale=ui.row();card.addView(scale);TextView left=ui.text("−120 min",11,ui.muted),zero=ui.text("0",11,ui.muted),right=ui.text("+120 min",11,ui.muted);
        left.setGravity(Gravity.START);zero.setGravity(Gravity.CENTER);right.setGravity(Gravity.END);for(TextView v:new TextView[]{left,zero,right})scale.addView(v,new LinearLayout.LayoutParams(0,-2,1));
        if(morning){riseSolar=raw;riseOffset=offset;riseEffective=effect;risePreview=scene;}else{setSolar=raw;setOffset=offset;setEffective=effect;setPreview=scene;}
        if(Build.VERSION.SDK_INT>=30)slider.setStateDescription(offsetText(morning?riseDraft:setDraft));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int progress,boolean user){int value=progress*5-120;if(morning)riseDraft=value;else setDraft=value;if(Build.VERSION.SDK_INT>=30)b.setStateDescription(offsetText(value));render();}});
    }
    private String offsetText(int n){return n==0?getString(R.string.solar_time):getString(n<0?R.string.offset_before:R.string.offset_after,Math.abs(n));}
    boolean dirty(){return draftCity!=null||riseDraft!=co.store.config.getInt("riseOffset",0)||setDraft!=co.store.config.getInt("setOffset",0)||co.store.config.getBoolean("offsetReview",false);}
    boolean saveSettings(){
        if(!ScheduleSettings.valid(riseDraft)||!ScheduleSettings.valid(setDraft)){toast(getString(R.string.invalid_offsets));return false;}
        if(draftCity==null&&!co.store.located()){CityPicker.show(this);return false;}
        try{
            SharedPreferences.Editor e=co.store.config.edit().putInt("riseOffset",riseDraft).putInt("setOffset",setDraft).putBoolean("offsetReview",false);
            if(draftCity!=null)co.store.cityChanges(e,draftCity);
            if(!e.commit())throw new IllegalStateException();draftCity=null;co.changed();render();toast(getString(R.string.settings_saved));return true;
        }catch(Exception e){toast(getString(R.string.save_failed));return false;}
    }
    private void render(){
        if(ui==null)return;
        if(section()){if(settings!=null)settings.update();return;}
        if(navigation.setup()){
            if(introStatus!=null){String status=navigation.step==1?(co.service!=null?getString(R.string.accessibility_active):getString(R.string.accessibility_later)):navigation.step==2?getString(R.string.setup_from_menu):draftCity!=null?getString(R.string.selected_city_prefix)+draftCity.name:co.store.located()?co.store.cityName():co.location.message();if(!status.contentEquals(introStatus.getText()))introStatus.setText(status);}
            return;
        }
        if(city==null)return;
        String name=draftCity!=null?draftCity.name:co.store.cityName();
        if(draftCity==null&&co.store.located()&&co.store.genericCityName())name=getString(R.string.your_location);
        String subtitle=draftCity!=null?getString(R.string.change_city_unsaved):getString(R.string.change_city);
        SpannableString text=new SpannableString(name+"\n"+subtitle);int start=name.length()+1;
        text.setSpan(new AbsoluteSizeSpan(12,true),start,text.length(),0);text.setSpan(new ForegroundColorSpan(ui.blue),start,text.length(),0);text.setSpan(new StyleSpan(Typeface.NORMAL),start,text.length(),0);
        if(!text.toString().contentEquals(city.getText()))city.setText(text);city.setContentDescription(getString(R.string.change_city_prefix)+name);
        ZoneId zone=draftCity!=null?ZoneId.of(draftCity.zone):co.store.zone();SolarSchedule.Plan p=null;
        if(draftCity!=null||co.store.located())try{p=SolarSchedule.plan(System.currentTimeMillis(),zone,draftCity!=null?draftCity.lat:co.store.lat(),draftCity!=null?draftCity.lon:co.store.lon(),riseDraft,setDraft);}catch(Exception ignored){}
        DateTimeFormatter f=DateTimeFormatter.ofPattern("HH:mm",AppLanguage.locale(this)).withZone(zone);
        offsetFields(p==null?null:p.sunrise,riseDraft,riseSolar,riseOffset,riseEffective,true,f);
        offsetFields(p==null?null:p.sunset,setDraft,setSolar,setOffset,setEffective,false,f);
        risePreview.preview(riseDraft,p!=null&&p.sunrise!=null);setPreview.preview(setDraft,p!=null&&p.sunset!=null);
        updating=true;enabled.setChecked(co.store.enabled());updating=false;
        boolean incomplete=!co.store.located()||co.service==null;
        setup.setVisibility(incomplete?View.VISIBLE:View.GONE);setup.setText(!co.store.located()?getString(R.string.choose_city_start):getString(R.string.enable_accessibility));
        boolean legacy=co.store.config.getBoolean("offsetReview",false);review.setVisibility(legacy?View.VISIBLE:View.GONE);review.setText(getString(R.string.legacy_offset_review));
        ui.enabled(save,dirty());saveHint.setText(getString(dirty()?R.string.save_hint:R.string.no_unsaved_changes));
    }
    private void offsetFields(Long instant,int offset,TextView raw,TextView delta,TextView effect,boolean morning,DateTimeFormatter f){
        raw.setText(instant==null?(co.store.located()||draftCity!=null?getString(R.string.solar_event_unavailable):getString(R.string.choose_location_times)):(morning?getString(R.string.sunrise_at_prefix):getString(R.string.sunset_at_prefix))+f.format(Instant.ofEpochMilli(instant)));
        delta.setText(offsetText(offset));effect.setText(instant==null?getString(R.string.time_not_set):getString(morning?R.string.switch_day_at:R.string.switch_night_at,f.format(Instant.ofEpochMilli(instant+offset*60000L))));
    }
    private LinearLayout actionArea(){
        LinearLayout area=ui.column();area.setPadding(0,ui.dp(12),0,0);
        // Keep actions reachable when landscape or enlarged text leaves little content height.
        boolean compact=getResources().getConfiguration().screenHeightDp<560||getResources().getConfiguration().fontScale>=1.3f;
        (compact?body:root).addView(area);return area;
    }
    private void rememberScroll(){if(scroll!=null)scrollPositions.putInt(navigation.page,scroll.getScrollY());}
    void rebuild(){resumeScroll=scroll==null?0:scroll.getScrollY();build();}
    private void navigate(String destination){
        rememberScroll();if(!navigation.select(destination))return;
        resumeScroll=scrollPositions.getInt(navigation.page,0);build();
    }
    void home(){navigate("home");}
    void openSettings(){openSection("configuration");}
    void openSection(String section){navigate("section:"+section);}
    void startSetup(){rememberScroll();navigation.startSetup();resumeScroll=0;build();}
    private void finishSetup(){co.store.config.edit().putBoolean("setupComplete",true).apply();navigation.finishSetup();resumeScroll=scrollPositions.getInt(navigation.page,0);build();}
    void locate(){
        if(!co.location.permission()){
            boolean denied=co.store.config.getBoolean("locationRequested",false)&&!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
            if(denied){new AlertDialog.Builder(this).setTitle(getString(R.string.phone_location)).setMessage(getString(R.string.location_permission_message)).setPositiveButton(getString(R.string.open_settings),(d,w)->appSettings()).setNegativeButton(getString(R.string.not_now),null).show();return;}
            co.store.config.edit().putBoolean("locationRequested",true).apply();requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);return;
        }
        draftCity=null;co.location.refresh(true);toast(getString(R.string.finding_phone_location));render();
    }
    void appSettings(){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
    void exactSettings(){if(Build.VERSION.SDK_INT>=31)startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));else toast(getString(R.string.exact_available));}
    private void intro(){
        ui.space(body,16);TextView progress=ui.add(body,getString(R.string.setup_step,navigation.step+1,3),13,ui.muted);progress.setAccessibilityHeading(true);
        ProgressBar steps=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);steps.setMax(3);steps.setProgress(navigation.step+1);steps.setProgressTintList(ColorStateList.valueOf(ui.blue));steps.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);body.addView(steps,new LinearLayout.LayoutParams(-1,ui.dp(8)));ui.space(body,24);
        if(navigation.step==0){ui.title(body,getString(R.string.intro_light),28);ui.space(body,12);ui.add(body,getString(R.string.intro_location),16,ui.muted);
            ui.button(body,getString(R.string.choose_city),false,v->CityPicker.show(this));ui.button(body,getString(R.string.use_phone_location),false,v->locate());
        }else if(navigation.step==1){ui.title(body,getString(R.string.intro_timing),28);ui.space(body,12);ui.add(body,getString(R.string.intro_accessibility),16,ui.muted);
            ui.button(body,getString(R.string.configure_accessibility),false,v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }else{ui.title(body,getString(R.string.intro_ready),28);ui.space(body,12);ui.add(body,getString(R.string.intro_permissions),16,ui.muted);
            ui.button(body,getString(R.string.configure_exact),false,v->exactSettings());ui.button(body,getString(R.string.background_location),false,v->appSettings());}
        ui.space(body,16);introStatus=ui.add(body,"",14,ui.muted);introStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout actions=actionArea();ui.button(actions,navigation.step==2?getString(navigation.setupOrigin.equals("home")?R.string.open_app:R.string.finish_setup):getString(R.string.continue_button),true,v->{
            try{if(draftCity!=null){co.store.selectCity(draftCity);draftCity=null;co.changed();}}
            catch(Exception e){toast(getString(R.string.save_failed));return;}
            if(navigation.step<2){navigation.step++;resumeScroll=0;build();}else finishSetup();
        });ui.button(actions,getString(R.string.setup_later),false,v->finishSetup());
    }
    @Override protected void onSaveInstanceState(Bundle b){rememberScroll();b.putBoolean("menuOpen",drawer!=null&&drawer.isShowing());b.putBundle("scrollPositions",scrollPositions);b.putInt("rise",riseDraft);b.putInt("set",setDraft);b.putString("city",draftCity==null?"":draftCity.json());b.putString("page",navigation.page);b.putInt("step",navigation.step);b.putString("setupOrigin",navigation.setupOrigin);b.putInt("scroll",scroll==null?0:scroll.getScrollY());super.onSaveInstanceState(b);}
    @Override protected void onResume(){super.onResume();if(ui.dark!=Ui.isDark(this)||!getResources().getConfiguration().getLocales().get(0).getLanguage().equals(AppLanguage.locale(this).getLanguage())){recreate();return;}co.foreground=true;co.changed();co.location.refresh(true);catalog.observer=()->render();handler.post(refresh);}
    @Override protected void onPause(){handler.removeCallbacks(refresh);catalog.observer=null;co.foreground=false;if(!co.location.background())co.location.stop();super.onPause();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] results){super.onRequestPermissionsResult(r,p,results);if(r==10&&co.location.permission()){draftCity=null;co.location.refresh(true);}co.changed();render();}
    @Override public void onBackPressed(){
        if(drawer!=null&&drawer.isShowing()){drawer.dismiss();return;}
        if(cityDialog!=null&&cityDialog.isShowing()){cityDialog.dismiss();return;}
        rememberScroll();
        if(navigation.back()){resumeScroll=navigation.setup()?0:scrollPositions.getInt(navigation.page,0);build();return;}
        if(dirty())new AlertDialog.Builder(this).setTitle(getString(R.string.unsaved_changes)).setMessage(getString(R.string.save_before_exit)).setPositiveButton(getString(R.string.save_and_exit),(d,w)->{if(saveSettings())finish();}).setNegativeButton(getString(R.string.exit_without_saving),(d,w)->finish()).setNeutralButton(getString(R.string.stay),null).show();else finish();
    }
    void toast(String value){Toast.makeText(this,value,Toast.LENGTH_SHORT).show();}
    @Override protected void onDestroy(){if(drawer!=null)drawer.dismiss();if(cityDialog!=null)cityDialog.dismiss();super.onDestroy();}
}
