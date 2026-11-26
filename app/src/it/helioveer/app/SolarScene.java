package it.helioveer.app;

/** Geometry shared by the Canvas scene and JVM checks, in density-independent units. */
final class SolarScene {
    static final int MIN_HEIGHT=72,MAX_HEIGHT=136;
    private SolarScene(){}
    static int fitHeight(int viewport,int other,int minimum,int maximum){return Math.max(minimum,Math.min(maximum,(viewport-other)/2));}
    static float clamp(float n,float low,float high){return Math.max(low,Math.min(high,n));}
    static float smooth(float n){float t=clamp(n,0,1);return t*t*(3-2*t);}
    static float radius(float height){return clamp(height*.14f,10,20);}
    static float horizon(float height){return height-10;}
    static float x(float width,float radius,int side,float progress){
        float gap=radius*1.12f,span=Math.max(0,width/2-gap-radius*1.55f-8);
        return width/2+side*(gap+span*Math.max(0,progress));
    }
    static float y(float height,float radius,float progress){
        float base=horizon(height)+radius*.78f,rise=base-radius*1.55f-8;
        return base-rise*(float)Math.sin(clamp(progress,-.45f,1)*(float)Math.PI/2);
    }
    static float light(boolean morning,int offset){float t=smooth((offset+85)/170f);return morning?t:1-t;}
    static float decorations(float progress){return smooth(Math.max(0,progress)/.18f);}
    static float starX(float radius,int index){return (float)Math.cos((index-2)*Math.PI/4)*radius*1.35f;}
    static float starY(float radius,int index){return (float)Math.sin((index-2)*Math.PI/4)*radius*1.35f;}
    static float starRadius(float radius,int index){return radius*(index==0?.20f:index==1?.22f:.18f);}
    static float starOpacity(float height,float radius,float bodyY,int index,float decoration){
        float clearance=horizon(height)-(bodyY+starY(radius,index)+starRadius(radius,index));
        return decoration*smooth(clearance/(radius*.25f));
    }
    static int blend(int a,int b,float t){
        int red=Math.round(((a>>16)&255)*(1-t)+((b>>16)&255)*t);
        int green=Math.round(((a>>8)&255)*(1-t)+((b>>8)&255)*t);
        int blue=Math.round((a&255)*(1-t)+(b&255)*t);
        return 0xff000000|(red<<16)|(green<<8)|blue;
    }
    static int sky(int night,int twilight,int day,float light){
        return light<.5f?blend(night,twilight,light*2):blend(twilight,day,light*2-1);
    }
}
