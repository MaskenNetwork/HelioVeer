package it.helioveer.app;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

final class CityPicker {
    static void show(MainActivity a){
        if(a.cityDialog!=null&&a.cityDialog.isShowing())return;
        Ui u=a.ui;Dialog dialog=new Dialog(a);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);a.cityDialog=dialog;
        LinearLayout body=u.column();body.setPadding(u.dp(16),u.dp(8),u.dp(16),u.dp(16));
        LinearLayout header=u.row();body.addView(header);
        TextView title=u.title(header,a.getString(R.string.your_city),20);title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        header.addView(u.icon(R.drawable.ic_close,a.getString(R.string.close),v->dialog.dismiss()),new LinearLayout.LayoutParams(u.dp(48),u.dp(48)));
        LinearLayout field=u.row();field.setBackground(u.surface(u.buttonFill,14,true));body.addView(field,new LinearLayout.LayoutParams(-1,-2));
        EditText input=new EditText(a);input.setSingleLine();input.setTextColor(u.ink);input.setHintTextColor(u.muted);input.setHint(a.getString(R.string.city_search_hint));input.setTextSize(16);input.setMinHeight(u.dp(56));input.setPadding(u.dp(16),u.dp(12),0,u.dp(12));input.setBackgroundColor(android.graphics.Color.TRANSPARENT);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);input.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_EXTRACT_UI);input.setContentDescription(a.getString(R.string.city_search_description));field.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        ImageButton clear=u.icon(R.drawable.ic_close,a.getString(R.string.clear_search),v->input.setText(""));field.addView(clear,new LinearLayout.LayoutParams(u.dp(48),u.dp(48)));clear.setVisibility(View.INVISIBLE);
        Switch offline=u.toggle(a.getString(R.string.search_offline),false);offline.setVisibility(a.catalog.available()?View.VISIBLE:View.GONE);body.addView(offline);
        LinearLayout feedback=u.row();feedback.setPadding(0,u.dp(8),0,u.dp(8));body.addView(feedback);
        TextView note=u.add(feedback,a.getString(R.string.search_minimum),13,u.muted);note.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ProgressBar progress=new ProgressBar(a);progress.setIndeterminateTintList(ColorStateList.valueOf(u.blue));progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);feedback.addView(progress,new LinearLayout.LayoutParams(u.dp(24),u.dp(24)));progress.setVisibility(View.GONE);
        ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);LinearLayout results=u.column();scroll.addView(results);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        u.add(results,a.getString(R.string.city_search_help),14,u.muted);
        Button usePhone=u.button(body,a.getString(R.string.use_phone_location_short),false,v->{dialog.dismiss();a.locate();});
        body.addOnLayoutChangeListener((v,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
            // Leave room for results when the keyboard reduces the available height.
            boolean compact=bottom-top<Math.min(u.dp(400),u.dp(a.getResources().getConfiguration().screenHeightDp*.75f));
            usePhone.setVisibility(compact?View.GONE:View.VISIBLE);
            offline.setVisibility(!compact&&a.catalog.available()?View.VISIBLE:View.GONE);
        });
        final int[] request={0};
        Runnable search=()->{
            String query=input.getText().toString().trim();int serial=++request[0];results.removeAllViews();scroll.scrollTo(0,0);
            if(query.length()<2){note.setText(a.getString(R.string.search_minimum));progress.setVisibility(View.GONE);u.add(results,a.getString(offline.isChecked()?R.string.offline_names_hint:R.string.city_search_help),14,u.muted);return;}
            note.setText(a.getString(R.string.searching));progress.setVisibility(View.VISIBLE);
            a.catalog.search(query,offline.isChecked(),(cities,status)->{
                if(!dialog.isShowing()||a.isFinishing()||serial!=request[0])return;
                results.removeAllViews();note.setText(status);progress.setVisibility(View.GONE);
                boolean failed=status==R.string.search_unavailable||status==R.string.catalog_unavailable||status==R.string.network_unavailable;
                if(cities.isEmpty()&&!failed){u.space(results,16);u.add(results,a.getString(R.string.no_cities),14,u.muted);}
                if(offline.isChecked()||status==R.string.results_fallback){u.add(results,a.getString(a.catalog.needsUpdate()?R.string.catalog_names_update:R.string.offline_names_hint),13,u.muted);u.space(results,8);}
                for(CityRecord city:cities){
                    Button b=u.button(results,city.name+"\n"+city.subtitle(a),false,v->{
                        a.draftCity=city;InputMethodManager ime=(InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE);ime.hideSoftInputFromWindow(input.getWindowToken(),0);
                        dialog.dismiss();a.rebuild();
                    });b.setTextColor(u.ink);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setTextSize(15);
                }
            });
        };
        input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){request[0]++;clear.setVisibility(s.length()>0?View.VISIBLE:View.INVISIBLE);a.handler.removeCallbacks(search);a.handler.postDelayed(search,350);}public void afterTextChanged(Editable e){}});
        input.setOnEditorActionListener((v,action,event)->{if(action!=EditorInfo.IME_ACTION_SEARCH)return false;a.handler.removeCallbacks(search);search.run();((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);return true;});
        offline.setOnCheckedChangeListener((v,value)->{request[0]++;a.handler.removeCallbacks(search);a.handler.post(search);});
        dialog.setOnDismissListener(d->{request[0]++;a.handler.removeCallbacks(search);if(a.cityDialog==dialog)a.cityDialog=null;});
        body.setFocusableInTouchMode(true);body.requestFocus();dialog.setContentView(body);dialog.setCanceledOnTouchOutside(true);dialog.setTitle(a.getString(R.string.your_city));
        Window window=dialog.getWindow();window.setBackgroundDrawable(u.rounded(u.card,20));window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);dialog.show();
        window.setLayout(Math.min(u.dp(560),a.getResources().getDisplayMetrics().widthPixels-u.dp(24)),-1);
    }
}
