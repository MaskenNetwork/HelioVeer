package it.helioveer.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Slider-driven landscape: no tween may lag behind the selected time. */
final class SolarView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path(),moon=new Path(),cutout=new Path(),clip=new Path();
    private final RectF bounds=new RectF();
    private final DashPathEffect dashes=new DashPathEffect(new float[]{3,6},0);
    private final boolean morning;
    private int offset;
    private boolean available;
    SolarView(Context c,boolean morning){
        super(c);this.morning=morning;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription(getResources().getString(R.string.preview_unavailable));
    }
    void preview(int value,boolean hasEvent){
        value=Math.max(-120,Math.min(120,value));
        if(offset==value&&available==hasEvent)return;
        offset=value;available=hasEvent;
        String timing=value==0?getResources().getString(R.string.solar_time):getResources().getString(value<0?R.string.offset_before:R.string.offset_after,Math.abs(value));
        int body=value==0?R.string.sun_and_moon:(morning?value>0:value<0)?R.string.sun:R.string.moon;
        setContentDescription(!hasEvent?getResources().getString(R.string.preview_unavailable):
            getResources().getString(R.string.preview_description,getResources().getString(morning?R.string.sunrise:R.string.sunset),timing,
                getResources().getString(body),getResources().getString(morning?R.string.day:R.string.night)));
        postInvalidateOnAnimation();
    }
    private void fill(int color){
        paint.setShader(null);paint.setPathEffect(null);paint.setStyle(Paint.Style.FILL);paint.setColor(color);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float density=getResources().getDisplayMetrics().density,w=getWidth()/density,h=getHeight()/density;
        if(w<=32||h<40)return;
        int saved=canvas.save();canvas.scale(density,density);
        bounds.set(0,0,w,h);clip.reset();clip.addRoundRect(bounds,12,12,Path.Direction.CW);canvas.clipPath(clip);
        float horizon=SolarScene.horizon(h),r=SolarScene.radius(h),light=SolarScene.light(morning,available?offset:0);
        fill(Color.WHITE);
        paint.setShader(new LinearGradient(0,0,0,horizon,
            SolarScene.sky(0xff00192e,0xff30416e,0xff5baedc,light),
            SolarScene.sky(0xff102c4c,0xffeca07d,0xffd2ecf5,light),Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,paint);
        int sky=canvas.save();canvas.clipRect(0,0,w,horizon);
        if(available){
            fill(0xfffff2e4);paint.setAlpha(Math.round(166*(1-light)));
            star(canvas,w*.12f,horizon*.24f,1.6f);star(canvas,w*.30f,horizon*.13f,1.1f);
            star(canvas,w*.64f,horizon*.16f,1.5f);star(canvas,w*.86f,horizon*.31f,1);
            trail(canvas,w,h,r,-1,!morning);trail(canvas,w,h,r,1,morning);
            body(canvas,w,h,r,-1,!morning,-offset/120f);
            body(canvas,w,h,r,1,morning,offset/120f);
        }
        canvas.restoreToCount(sky);
        fill(0x3300192e);canvas.drawRect(0,horizon,w,h,paint);
        fill(0x8cfff2e4);paint.setStrokeWidth(1);canvas.drawLine(0,horizon,w,horizon,paint);
        canvas.drawLine(w/2,horizon-3,w/2,horizon+4,paint);
        if(!available){fill(0x776b7b8b);canvas.drawRect(0,0,w,h,paint);}
        canvas.restoreToCount(saved);
    }
    private void trail(Canvas canvas,float w,float h,float r,int side,boolean sun){
        path.reset();
        for(int i=0;i<=32;i++){
            float q=i/32f,x=SolarScene.x(w,r,side,q),y=SolarScene.y(h,r,q);
            if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
        }
        fill(sun?0xffffe0a4:0xffd3dfff);paint.setAlpha(71);paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);paint.setPathEffect(dashes);canvas.drawPath(path,paint);
    }
    private void body(Canvas canvas,float w,float h,float r,int side,boolean sun,float q){
        float x=SolarScene.x(w,r,side,q),y=SolarScene.y(h,r,q);
        if(y-r*1.7f>SolarScene.horizon(h))return;
        float decoration=SolarScene.decorations(q);
        if(sun)sun(canvas,x,y,r,decoration);else moon(canvas,x,y,r,h,decoration);
    }
    private void sun(Canvas canvas,float x,float y,float r,float decoration){
        fill(Color.WHITE);paint.setAlpha(Math.round(255*decoration));
        paint.setShader(new RadialGradient(x,y,r*1.7f,new int[]{0x33ffc335,0x00ffc335},new float[]{.5f,1},Shader.TileMode.CLAMP));
        canvas.drawCircle(x,y,r*1.7f,paint);
        fill(Color.WHITE);
        paint.setShader(new LinearGradient(x-r,y-r,x+r,y+r,new int[]{0xffffe377,0xffffc432,0xffff9700},new float[]{0,.48f,1},Shader.TileMode.CLAMP));
        canvas.drawCircle(x,y,r,paint);
        paint.setAlpha(Math.round(255*decoration));paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(r*.16f);paint.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<8;i++){
            double a=i*Math.PI/4;float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
            canvas.drawLine(x+dx*r*1.23f,y+dy*r*1.23f,x+dx*r*1.47f,y+dy*r*1.47f,paint);
        }
    }
    private void moon(Canvas canvas,float x,float y,float r,float height,float decoration){
        moon.reset();moon.addCircle(x,y,r,Path.Direction.CW);
        cutout.reset();cutout.addCircle(x+r*.5f,y,r,Path.Direction.CW);moon.op(cutout,Path.Op.DIFFERENCE);
        fill(Color.WHITE);
        paint.setShader(new LinearGradient(x-r,y-r,x+r*.55f,y+r,new int[]{0xfffff8f0,0xffffebd4,0xffadc3ff},new float[]{0,.58f,1},Shader.TileMode.CLAMP));
        canvas.drawPath(moon,paint);
        for(int i=0;i<3;i++){
            float alpha=SolarScene.starOpacity(height,r,y,i,decoration);
            if(alpha<=0)continue;
            fill(0xfffff2e4);paint.setAlpha(Math.round(255*alpha));
            star(canvas,x+SolarScene.starX(r,i),y+SolarScene.starY(r,i),SolarScene.starRadius(r,i));
        }
    }
    private void star(Canvas canvas,float x,float y,float r){
        path.reset();path.moveTo(x,y-r);
        path.quadTo(x+r*.2f,y-r*.2f,x+r,y);path.quadTo(x+r*.2f,y+r*.2f,x,y+r);
        path.quadTo(x-r*.2f,y+r*.2f,x-r,y);path.quadTo(x-r*.2f,y-r*.2f,x,y-r);path.close();
        canvas.drawPath(path,paint);
    }
}
