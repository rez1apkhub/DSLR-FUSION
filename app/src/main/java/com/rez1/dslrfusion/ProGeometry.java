package com.rez1.dslrfusion;
public final class ProGeometry {
    private ProGeometry(){}
    public static final class Plan {
        public final double cropWidth,cropHeight,offsetX,offsetY;public final int width,height;
        Plan(double cw,double ch,int w,int h,double x,double y){cropWidth=cw;cropHeight=ch;width=w;height=h;offsetX=x;offsetY=y;}
    }
    public static Plan plan(int sw,int sh,ProSettings s,int edge){
        if(sw<=0||sh<=0||edge<=0)throw new IllegalArgumentException("Invalid photo size");
        double w=(s.rotation&1)==1?sh:sw,h=(s.rotation&1)==1?sw:sh;
        double rw=w,rh=h;double r=s.cropRatio();
        if(r>0){if(w/h>r)w=h*r;else h=w/r;}
        double scale=edge/Math.max(w,h);
        return new Plan(w,h,Math.max(1,(int)Math.round(w*scale)),Math.max(1,(int)Math.round(h*scale)),(rw-w)*s.v[ProSettings.CROP_X]/200.0,(rh-h)*s.v[ProSettings.CROP_Y]/200.0);
    }
    public static float[] focus(float px,float py,float vw,float vh,int iw,int ih){
        float[] f=PreviewMath.fit(iw,ih,vw,vh,1,0,0);
        if(f[2]<=f[0]||f[3]<=f[1])return null;
        if(px<f[0]||px>f[2]||py<f[1]||py>f[3])return null;
        return new float[]{(px-f[0])/(f[2]-f[0]),(py-f[1])/(f[3]-f[1])};
    }
}
