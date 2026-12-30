package com.rez1.dslrfusion;

/** Local, deterministic image processing. No network, models, or face geometry editing. */
public final class ProEngine {
    private ProEngine(){}
    static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
    static float mix(float a,float b,float t){return a+(b-a)*t;}
    static int ch(int p,int shift){return (p>>shift)&255;}
    static int pack(float r,float g,float b){return 0xff000000|Math.round(clamp(r,0,255))<<16|Math.round(clamp(g,0,255))<<8|Math.round(clamp(b,0,255));}
    public static boolean skin(int p){float r=ch(p,16),g=ch(p,8),b=ch(p,0);float max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b));return r>55&&g>25&&b>15&&r>g+7&&r>b+9&&max-min<150&&g>=b*.83f;}
    public static float curve(float x,int a,int m,int z){
        float t=clamp(x,0,1)*4;int i=Math.min(3,(int)t);float f=t-i;
        float p1=clamp(.25f+a/200f,0,1),p2=clamp(.5f+m/200f,0,1),p3=clamp(.75f+z/200f,0,1);
        // Permit creative non-monotone tone curves, but bound all outputs.
        switch(i){case 0:return mix(0,p1,f);case 1:return mix(p1,p2,f);case 2:return mix(p2,p3,f);default:return mix(p3,1,f);}
    }
    public static float focusMask(float x,float y,float aspect,ProSettings s){
        float dx=(x-s.v[ProSettings.FOCUS_X]/100f)*Math.max(1f,aspect);
        float dy=(y-s.v[ProSettings.FOCUS_Y]/100f)*Math.max(1f,1f/aspect);
        float radius=.09f+.59f*s.v[ProSettings.FOCUS_SIZE]/100f;
        float soft=.035f+.40f*s.v[ProSettings.FEATHER]/100f;
        float t=clamp(((float)Math.sqrt(dx*dx+dy*dy)-radius)/soft,0,1);
        return t*t*(3-2*t);
    }
    public static int mixPixel(int a,int b,float t){return pack(mix(ch(a,16),ch(b,16),t),mix(ch(a,8),ch(b,8),t),mix(ch(a,0),ch(b,0),t));}
    public static float hueDistance(float a,float b){float d=Math.abs(a-b)%360;return Math.min(d,360-d);}
    public static final class Processor {
        final ProSettings s;final int[] a;final float[][] tone=new float[4][256];final float exposure,contrast;
        final boolean hsl,neutral,detailOn; final int[] activeBands;
        public Processor(ProSettings settings){s=settings.copy();a=s.v;neutral=s.neutralPixels();exposure=(float)Math.pow(2,a[ProSettings.EXP]/50f);contrast=(float)Math.pow(2,a[ProSettings.CONTRAST]/100f);int count=0;int[] bands=new int[8];for(int i=0;i<8;i++){int k=s.hslIndex(i,0);if(a[k]!=0||a[k+1]!=0||a[k+2]!=0)bands[count++]=i;}
            activeBands=java.util.Arrays.copyOf(bands,count);hsl=count>0;detailOn=a[ProSettings.DENOISE]!=0||a[ProSettings.SHARP]!=0||a[ProSettings.CLARITY]!=0;
            for(int c=0;c<4;c++)for(int k=0;k<256;k++){int z=ProSettings.CURVE_BASE+c*3;tone[c][k]=curve(k/255f,a[z],a[z+1],a[z+2])*255;}
        }
        float lookup(int c,float x){x=clamp(x,0,255);int i=Math.min(254,(int)x);return mix(tone[c][i],tone[c][i+1],x-i);}
        float luminance(int p){return .2126f*ch(p,16)+.7152f*ch(p,8)+.0722f*ch(p,0);}
        float localAverage(int p,int l,int r,int u,int d,int shift){
            return (ch(l,shift)+ch(r,shift)+ch(u,shift)+ch(d,shift)+ch(p,shift)*2f)/6f;
        }
        public int pixel(int p,int l,int r,int u,int d,int blurred,float x,float y,float aspect){
            return pixel(p,l,r,u,d,blurred,x,y,aspect,-1);
        }
        public int pixel(int p,int l,int r,int u,int d,int blurred,float x,float y,float aspect,float foreground){
            if(neutral)return p;
            boolean protect=s.skinProtect&&skin(p);
            float red=ch(p,16),green=ch(p,8),blue=ch(p,0);
            float lum=luminance(p)/255f,skinDetail=protect?.35f:1f;
            if(detailOn){float edge=Math.abs(luminance(p)-(luminance(l)+luminance(r)+luminance(u)+luminance(d))/4f);
            float smooth=a[ProSettings.DENOISE]/100f*.78f*skinDetail*clamp(1-edge/48f,0,1);
            float detail=(a[ProSettings.SHARP]/100f*.72f+a[ProSettings.CLARITY]/100f*.38f)*skinDetail*clamp(1-edge/200f,.35f,1f);
            float ar=localAverage(p,l,r,u,d,16),ag=localAverage(p,l,r,u,d,8),ab=localAverage(p,l,r,u,d,0);
            red=mix(red,ar,smooth)+(red-ar)*detail;green=mix(green,ag,smooth)+(green-ag)*detail;blue=mix(blue,ab,smooth)+(blue-ab)*detail;}
            if(a[ProSettings.BLUR]>0){float b=(foreground>=0?1-foreground:focusMask(x,y,aspect,s)*(protect?.12f:1))*a[ProSettings.BLUR]/100f;red=mix(red,ch(blurred,16),b);green=mix(green,ch(blurred,8),b);blue=mix(blue,ch(blurred,0),b);}
            float shadow=(1-lum)*(1-lum),high=lum*lum;
            float lift=a[ProSettings.BRIGHT]*.7f+a[ProSettings.SHADOW]*.80f*shadow+a[ProSettings.HIGHLIGHT]*.75f*high+
              a[ProSettings.HDR]*.65f*(shadow-high)+a[ProSettings.WHITE]*.5f*high+a[ProSettings.BLACK]*.5f*shadow;
            // Selective lighting follows a real person matte when available. Preserve bright highlights.
            if(foreground>=0){lift+=foreground*a[ProSettings.RELIGHT]*.64f*(1-lum*.85f)+(1-foreground)*a[ProSettings.BG_EXPOSURE]*.65f;}
            float haze=a[ProSettings.DEHAZE]/100f;
            lift+=(lum-.52f)*haze*32;
            red=(red*exposure-127.5f)*contrast+127.5f+lift;green=(green*exposure-127.5f)*contrast+127.5f+lift;blue=(blue*exposure-127.5f)*contrast+127.5f+lift;
            float skinColor=protect?.36f:1;
            red+=a[ProSettings.TEMP]*.35f*skinColor+a[ProSettings.TINT]*.22f*skinColor;
            green-=a[ProSettings.TINT]*.30f*skinColor;blue-=a[ProSettings.TEMP]*.35f*skinColor;blue+=a[ProSettings.TINT]*.17f*skinColor;
            float grey=.2126f*red+.7152f*green+.0722f*blue;
            float saturation=1+a[ProSettings.SAT]/100f*skinColor;
            float spread=(Math.max(red,Math.max(green,blue))-Math.min(red,Math.min(green,blue)))/255f;
            saturation+=a[ProSettings.VIBRANCE]/100f*clamp(1-spread,0,1)*.7f*skinColor;
            red=grey+(red-grey)*saturation;green=grey+(green-grey)*saturation;blue=grey+(blue-grey)*saturation;
            float film=a[ProSettings.CINEMA]/100f*skinColor;
            red+=film*(high*20-shadow*10);green+=film*shadow*6;blue+=film*(shadow*21-high*8);
            if(hsl){
                int q=hslBands(pack(red,green,blue),s,activeBands,skinColor);
                red=ch(q,16);green=ch(q,8);blue=ch(q,0);
            }
            red=lookup(1,lookup(0,red));green=lookup(2,lookup(0,green));blue=lookup(3,lookup(0,blue));
            grey=.2126f*red+.7152f*green+.0722f*blue;
            float mono=a[ProSettings.MONO]/100f;red=mix(red,grey,mono);green=mix(green,grey,mono);blue=mix(blue,grey,mono);
            float fade=a[ProSettings.FADE]/100f*.32f;red=mix(red,90,fade);green=mix(green,90,fade);blue=mix(blue,90,fade);
            float dx=x-.5f,dy=y-.5f;float vignette=1-a[ProSettings.VIGNETTE]/100f*clamp((dx*dx+dy*dy)*2.3f-.13f,0,.9f);
            return pack(red*vignette,green*vignette,blue*vignette);
        }
    }
    private static final float[] HUE_CENTERS={0,0,30,60,120,180,240,290};
    public static int hslEdit(int p,float hue,float sat,float light,int target){
        return hslCore(p,null,null,1,hue,sat,light,target);
    }
    private static int hslBands(int p,ProSettings s,int[] active,float skin){
        return hslCore(p,s,active,skin,0,0,0,0);
    }
    private static int hslCore(int p,ProSettings recipe,int[] active,float skin,float hue,float sat,float light,int target){
        float r=ch(p,16)/255f,g=ch(p,8)/255f,b=ch(p,0)/255f;
        float max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b)),d=max-min,l=(max+min)/2f;
        float h=0,s=d==0?0:d/(1-Math.abs(2*l-1));
        if(d!=0){if(max==r)h=60*((g-b)/d%6);else if(max==g)h=60*((b-r)/d+2);else h=60*((r-g)/d+4);if(h<0)h+=360;}
        if(recipe!=null){
            for(int band:active){float weight=band==0?1:s<.03f?0:clamp(1-hueDistance(h,HUE_CENTERS[band])/55,0,1);
                int k=recipe.hslIndex(band,0);hue+=recipe.v[k]*1.2f*weight*skin;sat+=recipe.v[k+1]/100f*weight*skin;light+=recipe.v[k+2]/100f*weight*skin;}
            sat=clamp(sat,-1,1);light=clamp(light,-1,1);
        }else{float weight=target==0?1:s<.03f?0:clamp(1-hueDistance(h,HUE_CENTERS[Math.max(1,Math.min(7,target))])/55,0,1);hue*=weight;sat*=weight;light*=weight;}
        h=((h+hue)%360+360)%360;s=clamp(s+sat*(sat>0?1-s:s),0,1);l=clamp(l+light*.45f,0,1);
        float c=(1-Math.abs(2*l-1))*s,x=c*(1-Math.abs((h/60)%2-1)),m=l-c/2;
        float rr=0,gg=0,bb=0;
        if(h<60){rr=c;gg=x;}else if(h<120){rr=x;gg=c;}else if(h<180){gg=c;bb=x;}else if(h<240){gg=x;bb=c;}else if(h<300){rr=x;bb=c;}else{rr=c;bb=x;}
        return pack((rr+m)*255,(gg+m)*255,(bb+m)*255);
    }
    /** Mask-weighted normalized blur. Exclude foreground colors before both passes. */
    public static int[] backgroundBlur(int[] pixels,float[] foreground,int w,int h,int radius){
        if(radius<1)return pixels.clone();
        int n=w*h;float[] weights=new float[n],red=new float[n],green=new float[n],blue=new float[n];
        for(int i=0;i<n;i++){float a=1-clamp(foreground[i],0,1);weights[i]=a;red[i]=ch(pixels[i],16)*a;green[i]=ch(pixels[i],8)*a;blue[i]=ch(pixels[i],0)*a;}
        float[] ww=box(weights,w,h,radius),rr=box(red,w,h,radius),gg=box(green,w,h,radius),bb=box(blue,w,h,radius);
        int[] out=new int[n];for(int i=0;i<n;i++)out[i]=ww[i]>.0001f?pack(rr[i]/ww[i],gg[i]/ww[i],bb[i]/ww[i]):pixels[i];return out;
    }
    private static float[] box(float[] input,int w,int h,int radius){
        float[] tmp=new float[input.length],out=new float[input.length];int n=radius*2+1;
        for(int y=0;y<h;y++){float sum=0;for(int dx=-radius;dx<=radius;dx++)sum+=input[y*w+Math.max(0,Math.min(w-1,dx))];for(int x=0;x<w;x++){tmp[y*w+x]=sum/n;sum+=input[y*w+Math.min(w-1,x+radius+1)]-input[y*w+Math.max(0,x-radius)];}}
        for(int x=0;x<w;x++){float sum=0;for(int dy=-radius;dy<=radius;dy++)sum+=tmp[Math.max(0,Math.min(h-1,dy))*w+x];for(int y=0;y<h;y++){out[y*w+x]=sum/n;sum+=tmp[Math.min(h-1,y+radius+1)*w+x]-tmp[Math.max(0,y-radius)*w+x];}}
        return out;
    }
    /** Two-pass box blur of a small preview grid. O(n*radius), bounded to a few hundred pixels. */
    public static int[] blurGrid(int[] pixels,int w,int h,int radius){
        if(radius<1)return pixels.clone();int[] tmp=new int[pixels.length],out=new int[pixels.length];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)tmp[y*w+x]=average(pixels,w,h,x,y,radius,true);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)out[y*w+x]=average(tmp,w,h,x,y,radius,false);
        return out;
    }
    private static int average(int[] p,int w,int h,int x,int y,int r,boolean horizontal){
        int sr=0,sg=0,sb=0,n=2*r+1;
        for(int z=-r;z<=r;z++){int col=horizontal?Math.max(0,Math.min(w-1,x+z)):x,row=horizontal?y:Math.max(0,Math.min(h-1,y+z));int q=p[row*w+col];sr+=ch(q,16);sg+=ch(q,8);sb+=ch(q,0);}
        return 0xff000000|(sr/n)<<16|(sg/n)<<8|sb/n;
    }
}
