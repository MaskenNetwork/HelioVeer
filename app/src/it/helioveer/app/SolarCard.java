package it.helioveer.app;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.function.IntConsumer;

/** One event, with a fixed natural time beside the live Maps change time. */
final class SolarCard extends LinearLayout {
    private final Ui ui;
    private final boolean morning;
    private final TextView naturalTime,effectiveTime,status;
    private final LinearLayout natural,clocks,effective;
    private final SeekBar slider;
    private final SolarView scene;
    private Long solar;
    private DateTimeFormatter formatter;
    SolarCard(Ui ui,boolean morning,int offset,IntConsumer changed){
        super(ui.a);this.ui=ui;this.morning=morning;setOrientation(VERTICAL);
        setPadding(ui.dp(10),ui.dp(8),ui.dp(10),ui.dp(8));
        GradientDrawable background=ui.rounded(ui.card,20);background.setStroke(ui.dp(1),ui.dark?0xff28465d:0xffe4e9f1);setBackground(background);
        TextView title=ui.title(this,text(morning?R.string.sunrise:R.string.sunset),16);compactText(title);
        scene=new SolarView(ui.a,morning);
        LayoutParams sceneParams=new LayoutParams(-1,ui.dp(SolarScene.MIN_HEIGHT));sceneParams.topMargin=ui.dp(4);addView(scene,sceneParams);
        clocks=ui.row();LayoutParams clocksParams=new LayoutParams(-1,-2);clocksParams.topMargin=ui.dp(4);addView(clocks,clocksParams);
        natural=ui.column();natural.setMinimumHeight(ui.dp(48));natural.setGravity(Gravity.CENTER_VERTICAL);
        natural.setBackground(ui.surface(android.graphics.Color.TRANSPARENT,8,false));natural.setFocusable(true);natural.setClickable(true);
        clocks.addView(natural,new LayoutParams(0,-2,1));
        TextView naturalLabel=ui.add(natural,text(morning?R.string.natural_sunrise:R.string.natural_sunset),12,ui.muted);compactText(naturalLabel);
        naturalLabel.setTextColor(ui.blue);
        naturalTime=ui.add(natural,"—:—",20,ui.muted);compactText(naturalTime);
        naturalLabel.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);naturalTime.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        effective=ui.column();effective.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);clocks.addView(effective,new LayoutParams(0,-2,1));
        TextView effectiveLabel=ui.add(effective,text(morning?R.string.switch_day_label:R.string.switch_night_label),12,ui.muted);compactText(effectiveLabel);effectiveLabel.setGravity(Gravity.END);
        effectiveTime=ui.add(effective,"—:—",26,ui.ink);compactText(effectiveTime);effectiveTime.setGravity(Gravity.END);effectiveTime.setTypeface(Typeface.create("sans-serif-medium",0));
        status=ui.add(this,"",12,ui.muted);compactText(status);status.setVisibility(GONE);
        slider=new SeekBar(ui.a);slider.setMax(48);slider.setKeyProgressIncrement(1);slider.setProgress((offset+120)/5);
        int tint=morning?(ui.dark?ui.accent:0xff997010):ui.blue;
        slider.setProgressTintList(ColorStateList.valueOf(tint));slider.setThumbTintList(ColorStateList.valueOf(tint));slider.setProgressBackgroundTintList(ColorStateList.valueOf(ui.line));
        slider.setContentDescription(text(morning?R.string.sunrise_slider:R.string.sunset_slider));addView(slider,new LayoutParams(-1,ui.dp(48)));
        LinearLayout scale=ui.row();addView(scale,new LayoutParams(-1,-2));
        for(int i=0;i<3;i++){
            TextView label=ui.text(i==0?"−120 min":i==1?"0":"+120 min",11,ui.muted);compactText(label);
            label.setGravity(i==0?Gravity.START:i==1?Gravity.CENTER:Gravity.END);label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            scale.addView(label,new LayoutParams(0,-2,1));
        }
        natural.setOnClickListener(v->slider.setProgress(24));
        natural.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName(Button.class.getName());
            }
        });
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
            public void onProgressChanged(SeekBar bar,int progress,boolean user){updateTimes();changed.accept(progress*5-120);}
        });
    }
    private String text(int resource){return ui.a.getString(resource);}
    private void compactText(TextView view){view.setIncludeFontPadding(false);view.setLineSpacing(0,1);}
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight();
        float clockWidth=Math.max(naturalTime.getPaint().measureText("00:00"),effectiveTime.getPaint().measureText("00:00"))+ui.dp(8);
        boolean stacked=width>0&&width<clockWidth*2;
        int orientation=stacked?VERTICAL:HORIZONTAL;
        if(clocks.getOrientation()!=orientation){
            clocks.setOrientation(orientation);
            natural.setLayoutParams(new LayoutParams(stacked?-1:0,-2,stacked?0:1));
            effective.setLayoutParams(new LayoutParams(stacked?-1:0,-2,stacked?0:1));
        }
        super.onMeasure(widthSpec,heightSpec);
    }
    void times(Long instant,DateTimeFormatter formatter,String unavailable){
        solar=instant;this.formatter=formatter;
        natural.setEnabled(instant!=null);
        if(!unavailable.contentEquals(status.getText()))status.setText(unavailable);
        status.setVisibility(instant==null?VISIBLE:GONE);updateTimes();
    }
    private void updateTimes(){
        int offset=slider.getProgress()*5-120;
        String raw=solar==null?"—:—":formatter.format(Instant.ofEpochMilli(solar));
        String effective=solar==null?"—:—":formatter.format(Instant.ofEpochMilli(solar+offset*60000L));
        if(!raw.contentEquals(naturalTime.getText()))naturalTime.setText(raw);
        if(!effective.contentEquals(effectiveTime.getText()))effectiveTime.setText(effective);
        natural.setContentDescription(text(morning?R.string.natural_sunrise:R.string.natural_sunset)+" "+raw+". "+ui.a.getString(R.string.reset_solar_time,raw));
        natural.setTooltipText(ui.a.getString(R.string.reset_solar_time,raw));
        effectiveTime.setContentDescription(solar==null?text(R.string.time_not_set):ui.a.getString(morning?R.string.switch_day_at:R.string.switch_night_at,effective));
        if(Build.VERSION.SDK_INT>=30)slider.setStateDescription(effectiveTime.getContentDescription());
        else slider.setContentDescription(text(morning?R.string.sunrise_slider:R.string.sunset_slider)+". "+effectiveTime.getContentDescription());
        scene.preview(offset,solar!=null);
    }
    int sceneHeight(){return scene.getLayoutParams().height;}
    int measuredSceneHeight(){return scene.getMeasuredHeight();}
    void sceneHeight(int height){if(sceneHeight()!=height){LayoutParams lp=(LayoutParams)scene.getLayoutParams();lp.height=height;scene.setLayoutParams(lp);}}
}
