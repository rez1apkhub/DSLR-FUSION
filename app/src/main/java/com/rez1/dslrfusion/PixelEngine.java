package com.rez1.dslrfusion;

/** Conservative, geometry-preserving row-based enhancement. No inference or network. */
public final class PixelEngine {
    private PixelEngine(){}
    public static int[] dimensions(int w,int h,int longEdge){
        if(w<1||h<1||longEdge<1) throw new IllegalArgumentException("Invalid dimensions");
        double s=(double)longEdge/Math.max(w,h);
        return new int[]{Math.max(1,(int)Math.round(w*s)),Math.max(1,(int)Math.round(h*s))};
    }
    static int channel(int p,int shift){return (p>>>shift)&255;}
    static int clamp(double v){return (int)Math.max(0,Math.min(255,Math.round(v)));}
    static double luma(int p){return .2126*channel(p,16)+.7152*channel(p,8)+.0722*channel(p,0);}
    public static int pixel(int left,int center,int right,int top,int bottom,float amount,float denoise,boolean protect){
        if(amount==0 && denoise==0) return center;
        double r=channel(center,16),g=channel(center,8),b=channel(center,0),lum=luma(center);
        // Edge-sensitive 5-point bilateral-style filter; preserve fine details and skin.
        double rs=r*2,gs=g*2,bs=b*2,weight=2;
        int a=left;
        for(int i=0;i<4;i++){
            if(i==1)a=right; else if(i==2)a=top; else if(i==3)a=bottom;
            double diff=Math.abs(luma(a)-lum)+.25*(Math.abs(r-channel(a,16))+Math.abs(b-channel(a,0)));
            double k=Math.max(0,1-diff/32); k*=k;
            rs+=channel(a,16)*k;gs+=channel(a,8)*k;bs+=channel(a,0)*k;weight+=k;
        }
        boolean skin=r>g*.98 && r>b*1.06 && r-b>8 && g>30;
        double n=denoise*(protect&&skin?.24:.60);
        double rr=r+(rs/weight-r)*n,gg=g+(gs/weight-g)*n,bb=b+(bs/weight-b)*n;
        double t=lum/255, gentle=(4*t*(1-t))*(.52-t)*15*amount;
        double contrast=(lum-128)*.06*amount;
        double chroma=protect&&skin?.13:1;
        double color=.055*amount*chroma;
        // Do not reshape or replace any pixels; only mild tonal changes.
        double lift=(gentle+contrast)*(protect&&skin?.25:1);
        double cool=(.5-t)*3*amount*chroma;
        return (center&0xff000000)|(clamp(rr+lift+(rr-lum)*color-cool)<<16)|(clamp(gg+lift+(gg-lum)*color)<<8)|clamp(bb+lift+(bb-lum)*color+cool);
    }
}
