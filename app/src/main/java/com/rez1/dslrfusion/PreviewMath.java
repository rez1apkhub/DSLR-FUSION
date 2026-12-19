package com.rez1.dslrfusion;

/** Pure geometry for a fit-center, zoomable image comparison. */
public final class PreviewMath {
    private PreviewMath(){}
    public static float clamp(float value,float min,float max){return Math.max(min,Math.min(max,value));}
    public static float divider(float x,float width){return width<=0 ? .5f : clamp(x/width,0f,1f);}
    public static float[] fit(int iw,int ih,float vw,float vh,float zoom,float panX,float panY){
        if(iw<=0||ih<=0||vw<=0||vh<=0)return new float[]{0,0,0,0};
        float scale=Math.min(vw/iw,vh/ih)*clamp(zoom,1f,4f);
        float w=iw*scale,h=ih*scale;
        float x=(vw-w)/2+clamp(panX,-Math.max(0,(w-vw)/2),Math.max(0,(w-vw)/2));
        float y=(vh-h)/2+clamp(panY,-Math.max(0,(h-vh)/2),Math.max(0,(h-vh)/2));
        return new float[]{x,y,x+w,y+h};
    }
}
