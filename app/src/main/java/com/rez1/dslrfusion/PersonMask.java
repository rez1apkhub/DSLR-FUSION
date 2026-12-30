package com.rez1.dslrfusion;
/** Immutable normalized foreground confidences. No face identity recognition. */
public final class PersonMask {
    public final int width,height;private final float[] confidence;
    public PersonMask(int w,int h,float[] values){
        if(w<1||h<1||values.length!=(long)w*h)throw new IllegalArgumentException("Bad mask");
        width=w;height=h;confidence=values.clone();
        for(int i=0;i<confidence.length;i++)confidence[i]=Float.isFinite(confidence[i])?Math.max(0,Math.min(1,confidence[i])):0;
    }
    public float at(int x,int y){return confidence[y*width+x];}
    public float sample(float x,float y){
        float xx=Math.max(0,Math.min(width-1,x*(width-1))),yy=Math.max(0,Math.min(height-1,y*(height-1)));
        int a=(int)xx,b=(int)yy,c=Math.min(width-1,a+1),d=Math.min(height-1,b+1);
        return ProEngine.mix(ProEngine.mix(at(a,b),at(c,b),xx-a),ProEngine.mix(at(a,d),at(c,d),xx-a),yy-b);
    }
    public boolean hasPerson(){int n=0;for(float p:confidence)if(p>.70f)n++;return n>=Math.max(3,confidence.length*.012f);}
    public static float foreground(float confidence,float softness){
        float low=.22f-.12f*softness,high=.69f+.12f*softness;
        float t=ProEngine.clamp((confidence-low)/(high-low),0,1);return t*t*(3-2*t);
    }
}
