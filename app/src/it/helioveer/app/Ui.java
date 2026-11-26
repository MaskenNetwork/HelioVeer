package it.helioveer.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;

final class Ui {
    final Activity a;final boolean dark;final int bg,card,ink,muted,line,buttonFill,buttonBorder,accent=0xffffc44d,blue;
    Ui(Activity a,boolean dark){this.a=a;this.dark=dark;bg=dark?0xff071927:0xfff4f6fa;card=dark?0xff142e42:0xffffffff;ink=dark?0xfff0f5fc:0xff172c43;muted=dark?0xffb0c3d4:0xff576b80;line=dark?0xff3b566e:0xffdce3ed;buttonFill=dark?0xff294b65:0xffe8eef6;buttonBorder=dark?0xff54758e:0xffc4d1e0;blue=dark?0xffa5bcff:0xff3658ab;}
    static String appearance(SharedPreferences config){return AppearanceSettings.resolve(config.getString("appearanceMode",null),config.contains("darkTheme"),config.getBoolean("darkTheme",false));}
    static boolean isDark(Context c){return AppearanceSettings.dark(appearance(c.getSharedPreferences("config",0)),(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);}
    int dp(float n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout v=new LinearLayout(a);v.setOrientation(LinearLayout.VERTICAL);return v;}
    LinearLayout row(){LinearLayout v=new LinearLayout(a);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    GradientDrawable rounded(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    RippleDrawable surface(int color,int radius,boolean border){GradientDrawable g=rounded(color,radius);if(border)g.setStroke(dp(1),buttonBorder);return new RippleDrawable(ColorStateList.valueOf(dark?0x33ffffff:0x22172c43),g,null);}
    TextView text(String s,int size,int color){TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(3),1);return t;}
    TextView add(LinearLayout p,String s,int size,int color){TextView t=text(s,size,color);p.addView(t);return t;}
    TextView title(LinearLayout p,String s,int size){TextView t=add(p,s,size,ink);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setAccessibilityHeading(true);return t;}
    void space(LinearLayout p,int n){Space s=new Space(a);p.addView(s,new LinearLayout.LayoutParams(1,dp(n)));}
    LinearLayout card(LinearLayout p){LinearLayout c=column();c.setPadding(dp(16),dp(16),dp(16),dp(16));GradientDrawable g=rounded(card,20);g.setStroke(dp(1),dark?0xff28465d:0xffe4e9f1);c.setBackground(g);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(16);p.addView(c,lp);return c;}
    Button button(LinearLayout p,String label,boolean primary,View.OnClickListener listener){
        Button b=new Button(a);b.setAllCaps(false);b.setText(label);b.setTextSize(15);b.setTextColor(primary?0xff102538:ink);b.setTypeface(Typeface.create("sans-serif-medium",0));
        b.setBackground(surface(primary?accent:buttonFill,14,!primary));b.setStateListAnimator(null);b.setPadding(dp(16),dp(12),dp(16),dp(12));b.setMinHeight(dp(52));b.setGravity(Gravity.CENTER);
        b.setOnClickListener(listener);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);p.addView(b,lp);return b;
    }
    Button navigationItem(LinearLayout p,String label,boolean selected,View.OnClickListener action){
        Button b=button(p,label,false,action);b.setTextColor(selected?blue:ink);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setSelected(selected);b.setBackground(surface(selected?buttonFill:android.graphics.Color.TRANSPARENT,14,false));return b;
    }
    Button destructiveButton(LinearLayout p,String label,View.OnClickListener action){
        Button b=button(p,label,false,action);int color=dark?0xffffb4ab:0xffa62c2c;GradientDrawable g=rounded(android.graphics.Color.TRANSPARENT,14);g.setStroke(dp(1),color);b.setBackground(new RippleDrawable(ColorStateList.valueOf(dark?0x33ffffff:0x22172c43),g,null));b.setTextColor(color);return b;
    }
    RadioGroup choices(LinearLayout p){RadioGroup group=new RadioGroup(a);group.setOrientation(RadioGroup.VERTICAL);p.addView(group,new LinearLayout.LayoutParams(-1,-2));return group;}
    RadioButton choice(RadioGroup group,String label,boolean selected,View.OnClickListener action){
        RadioButton b=new RadioButton(a);b.setId(View.generateViewId());b.setText(label);b.setTextSize(16);b.setTextColor(ink);b.setButtonTintList(ColorStateList.valueOf(blue));b.setBackground(surface(android.graphics.Color.TRANSPARENT,12,false));
        b.setPadding(dp(8),dp(14),dp(12),dp(14));b.setCompoundDrawablePadding(dp(12));b.setMinHeight(dp(56));group.addView(b,new RadioGroup.LayoutParams(-1,-2));b.setChecked(selected);b.setOnClickListener(action);return b;
    }
    void divider(LinearLayout p){View v=new View(a);v.setBackgroundColor(line);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.topMargin=dp(12);lp.bottomMargin=dp(12);p.addView(v,lp);}
    TextView caption(LinearLayout p,String label){TextView t=add(p,label,12,muted);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setPadding(dp(12),dp(16),dp(12),dp(8));t.setAccessibilityHeading(true);return t;}
    void enabled(View v,boolean enabled){v.setEnabled(enabled);v.setAlpha(enabled?1:.45f);}
    Switch toggle(String label,boolean checked){Switch s=new Switch(a);s.setText(label);s.setTextSize(16);s.setTextColor(ink);s.setPadding(0,dp(12),0,dp(12));s.setSwitchPadding(dp(16));s.setMinHeight(dp(56));s.setChecked(checked);
        s.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{accent,dark?0xffa8b8c8:0xff8397ac}));
        s.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{dark?0xff786035:0xffffde91,line}));return s;}
    void center(TextView t){t.setGravity(Gravity.CENTER);}
    ImageButton icon(int resource,String label,View.OnClickListener action){ImageButton b=new ImageButton(a);b.setImageResource(resource);b.setImageTintList(ColorStateList.valueOf(ink));b.setContentDescription(label);b.setBackground(surface(android.graphics.Color.TRANSPARENT,14,false));b.setPadding(dp(12),dp(12),dp(12),dp(12));b.setOnClickListener(action);return b;}
}
