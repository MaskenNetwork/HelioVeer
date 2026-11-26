package it.helioveer.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Natural light changes at zero; Maps' color boundary follows the slider offset. */
final class SolarView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path moon=new Path(),cutout=new Path();
    private final boolean dark,morning;
    private float shownOffset;
    private int offset;
    private boolean available;
    private ValueAnimator transition;
    SolarView(Context c,boolean dark,boolean morning){super(c);this.dark=dark;this.morning=morning;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
    void preview(int value,boolean hasEvent){
        available=hasEvent;
        String timing=value==0?getResources().getString(R.string.solar_time):getResources().getString(value<0?R.string.offset_before:R.string.offset_after,Math.abs(value));
        setContentDescription(!hasEvent?getResources().getString(R.string.preview_unavailable):
            getResources().getString(R.string.preview_description,getResources().getString(morning?R.string.sunrise:R.string.sunset),timing,
                getResources().getString((morning?value>=0:value<0)?R.string.sun:R.string.moon),getResources().getString(morning?R.string.day:R.string.night)));
        if(offset==value){invalidate();return;}
        offset=value;if(transition!=null)transition.cancel();
        if(isShown()&&ValueAnimator.areAnimatorsEnabled()){
            transition=ValueAnimator.ofFloat(shownOffset,value);transition.setDuration(130);
            transition.addUpdateListener(a->{shownOffset=(float)a.getAnimatedValue();invalidate();});transition.start();
        }else{shownOffset=value;invalidate();}
    }
    private float dp(float n){return n*getResources().getDisplayMetrics().density;}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);float w=getWidth(),h=getHeight();if(w<=dp(32)||h<=0)return;
        float left=dp(16),right=w-dp(16),x=left+(right-left)*(shownOffset+120)/240f;
        float boundary=Math.max(.01f,Math.min(.99f,x/w));
        int day=dark?0xffeac16b:0xffffe5a0,night=dark?0xff223c78:0xff7085bd;
        paint.setAlpha(available?255:75);paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0,0,w,0,new int[]{morning?night:day,morning?night:day,morning?day:night,morning?day:night},
            new float[]{0,Math.max(0,boundary-.15f),Math.min(1,boundary+.15f),1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(0,dp(3),w,h-dp(3),dp(14),dp(14),paint);paint.setShader(null);paint.setAlpha(255);
        paint.setColor(dark?0xffe0e8f9:0xff253c61);paint.setAlpha(95);paint.setStrokeWidth(dp(1));
        paint.setPathEffect(new DashPathEffect(new float[]{dp(2),dp(3)},0));canvas.drawLine(w/2,dp(8),w/2,h-dp(8),paint);paint.setPathEffect(null);paint.setAlpha(255);
        if(!available)return;
        float y=h/2,r=dp(10),sun=Math.max(0,Math.min(1,.5f+(morning?shownOffset:-shownOffset)/14f));
        paint.setShader(new RadialGradient(x,y,dp(27),new int[]{0x66fff0be,Color.TRANSPARENT},null,Shader.TileMode.CLAMP));canvas.drawCircle(x,y,dp(27),paint);paint.setShader(null);
        if(sun>0){
            paint.setColor(0xfffff1ae);paint.setAlpha((int)(255*sun));canvas.drawCircle(x,y,r,paint);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(dp(1.7f));
            for(int i=0;i<8;i++){double angle=Math.PI*i/4;canvas.drawLine(x+(float)Math.cos(angle)*dp(14),y+(float)Math.sin(angle)*dp(14),x+(float)Math.cos(angle)*dp(17),y+(float)Math.sin(angle)*dp(17),paint);}
        }
        if(sun<1){
            moon.reset();moon.addCircle(x,y,dp(12),Path.Direction.CW);cutout.reset();cutout.addCircle(x+dp(7),y-dp(4),dp(11),Path.Direction.CW);moon.op(cutout,Path.Op.DIFFERENCE);
            paint.setColor(0xfff0f4ff);paint.setAlpha((int)(255*(1-sun)));canvas.drawPath(moon,paint);
            canvas.drawCircle(x-dp(10),y-dp(16),dp(1.4f),paint);canvas.drawCircle(x+dp(15),y+dp(9),dp(1),paint);
        }
        paint.setAlpha(255);
    }
    private void stop(){if(transition!=null){transition.cancel();transition=null;}shownOffset=offset;}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility!=VISIBLE)stop();}
    @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
}
