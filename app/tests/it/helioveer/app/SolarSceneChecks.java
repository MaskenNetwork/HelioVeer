package it.helioveer.app;

/** Regressions for horizon slivers, whole stars and adaptive scene sizing. */
public final class SolarSceneChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        for(float height:new float[]{72,88,112,136}){
            float r=SolarScene.radius(height),horizon=SolarScene.horizon(height);
            float zero=SolarScene.y(height,r,0);
            check(zero-r<horizon&&zero>horizon,"At zero only a small limb shows above the horizon");
            check(SolarScene.decorations(0)==0,"No floating rays or stars at zero");
            float previousX=0,previousY=Float.MAX_VALUE;
            for(int minutes=0;minutes<=120;minutes+=5){
                float q=minutes/120f,y=SolarScene.y(height,r,q),x=SolarScene.x(324,r,1,q);
                check(x>=previousX&&y<=previousY,"Dragging forward continuously raises the outgoing body");
                previousX=x;previousY=y;
                for(int star=0;star<3;star++){
                    float alpha=SolarScene.starOpacity(height,r,y,star,SolarScene.decorations(q));
                    check(alpha>=0&&alpha<=1,"Valid star opacity");
                    check(alpha==0||y+SolarScene.starY(r,star)+SolarScene.starRadius(r,star)<=horizon+.0001f,
                        "Every visible star fits wholly above the horizon");
                }
            }
            for(int star=0;star<3;star++){
                check(SolarScene.starOpacity(height,r,previousY,star,1)>.99f,"All three stars are visible at the upper end");
                check(SolarScene.starX(r,star)>=-.0001f&&SolarScene.starY(r,star)<=.0001f,"Stars occupy the top-right ray positions");
            }
            for(float width:new float[]{220,284,360,584})for(int side:new int[]{-1,1}){
                float x=SolarScene.x(width,r,side,1);
                check(x-r*1.55f>=0&&x+r*1.55f<=width,"The outer rays and stars fit narrow screens");
            }
        }
        for(int offset=-120;offset<=120;offset+=5){
            check(Math.abs(SolarScene.light(true,offset)+SolarScene.light(false,offset)-1)<.0001f,"Sunset mirrors sunrise lighting");
            check(Math.abs(SolarScene.light(true,offset)-SolarScene.light(false,-offset))<.0001f,"Reversing time reverses the light");
        }
        for(int scale:new int[]{1,2,3}){
            int min=72*scale,max=136*scale;
            for(int other:new int[]{390*scale,460*scale,740*scale})for(int viewport:new int[]{500*scale,660*scale,820*scale}){
                int chosen=SolarScene.fitHeight(viewport,other,min,max);
                check(chosen>=min&&chosen<=max,"Never crush the scene to fit enlarged text");
                check(other+2*min>viewport||other+2*chosen<=viewport,"Content fits whenever both minimum scenes fit");
            }
        }
        check(SolarScene.sky(0xff00192e,0xff30416e,0xff5baedc,0)==0xff00192e,"Night palette endpoint");
        check(SolarScene.sky(0xff00192e,0xff30416e,0xff5baedc,1)==0xff5baedc,"Day palette endpoint");
        System.out.println("PASS: "+checks+" solar scene, whole-star and adaptive-layout checks");
    }
}
