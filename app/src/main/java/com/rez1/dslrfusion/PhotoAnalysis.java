package com.rez1.dslrfusion;


/** Image-derived, bounded luminance/color statistics. These are not facial recognition. */
public final class PhotoAnalysis {
    public final float median,low,high,shadow,clipped,center,outer,saturation,noise;
    private PhotoAnalysis(float median,float low,float high,float shadow,float clipped,float center,float outer,float saturation,float noise){
        this.median=median;this.low=low;this.high=high;this.shadow=shadow;this.clipped=clipped;this.center=center;this.outer=outer;this.saturation=saturation;this.noise=noise;
    }
    private static int r(int p){return (p>>16)&255;}private static int g(int p){return (p>>8)&255;}private static int b(int p){return p&255;}
    static int lum(int p){return (54*r(p)+183*g(p)+19*b(p)+128)>>8;}
    private static float pct(int[] hist,int n,float q){int sum=0;for(int i=0;i<256;i++){sum+=hist[i];if(sum>=Math.max(1,n*q))return i/255f;}return 1;}
    public static PhotoAnalysis analyze(int[] pixels,int w,int h){
        if(w<=0||h<=0||pixels.length!=(long)w*h)throw new IllegalArgumentException("Invalid sample");
        int[] hist=new int[256];int dark=0,clip=0,n=pixels.length,cn=0,on=0,nn=0;double c=0,o=0,sat=0,noise=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int p=pixels[y*w+x],v=lum(p),hi=Math.max(r(p),Math.max(g(p),b(p))),lo=Math.min(r(p),Math.min(g(p),b(p)));
            hist[v]++;if(v<65)dark++;if(v>=248)clip++;sat+=(hi-lo)/255f;
            if(x>w*.2f&&x<w*.8f&&y>h*.2f&&y<h*.8f){c+=v;cn++;}else{o+=v;on++;}
            if(x>0&&x<w-1&&y>0&&y<h-1){
                int a=lum(pixels[y*w+x-1]),d=lum(pixels[y*w+x+1]),u=lum(pixels[(y-1)*w+x]),z=lum(pixels[(y+1)*w+x]);
                if(Math.abs(a-d)+Math.abs(u-z)<17){noise+=Math.abs(v-(a+d+u+z)/4f);nn++;}
            }
        }
        float med=pct(hist,n,.5f);
        return new PhotoAnalysis(med,pct(hist,n,.05f),pct(hist,n,.95f),dark/(float)n,clip/(float)n,cn==0?med:(float)(c/cn/255),on==0?med:(float)(o/on/255),(float)(sat/n),nn==0?0:(float)(noise/nn/255));
    }
    public boolean backlit(){return outer-center>.10f&&center<.52f;}
    public String summary(){
        return (median<.34f?"Dark exposure":median>.73f?"Bright exposure":"Balanced exposure")+
            (backlit()?" · Backlit center":"")+(clipped>.035f?" · Clipped highlights":"")+
            (noise>.018f?" · Visible fine variation":"");
    }
    /** Adds only image-dependent guidance. Master prompt text is stored separately and not changed. */
    public String masterPrompt(String master,int strength){
        StringBuilder p=new StringBuilder(master).append("\n\nPHOTO EDITING DIRECTIVE: Treat the uploaded image as the sole reference, not as a scene to recreate. Preserve each person's identity. Retain every person, face shape, eye direction, exact expression, age, pose, framing, clothing and meaningful background elements. Do not retouch facial structure, recolor skin, add makeup, modify text or invent objects. Use believable camera optics, naturally directional soft light, rich but realistic colors, clean detail and smooth tonal transitions. Keep people sharp; use depth-aware background blur only where appropriate; no cutout halos, plastic skin, artificial detail, film grain, text or watermark. ");
        if(strength==0)p.append("Apply subtle, faithful correction rather than restyling. ");
        else if(strength==2)p.append("Use stronger professional cinematic contrast and subject separation only where the scene supports it; identity and realism take priority. ");
        else p.append("Aim for professional DSLR portrait quality with natural warmth and dimensional lighting, not a heavily filtered photograph. ");
        p.append("Preflight statistics from the source (not face detection): ").append(summary()).append(". ");
        if(median<.42f||shadow>.3f||backlit())p.append("Lift dark subject regions with selective fill light and gentle shadow recovery; avoid over-brightening the whole frame. ");
        if(clipped>.035f||high>.94f)p.append("Tame bright sky/highlights and preserve available texture; don't invent missing detail. ");
        if(high-low<.52f)p.append("Recover depth with gradual midtone contrast, preserve black detail. ");
        if(saturation<.18f)p.append("Restore restrained vibrance without changing skin tone. ");
        if(saturation>.38f)p.append("Avoid further global saturation and color clipping. ");
        if(noise>.012f)p.append("Suppress digital noise conservatively without waxy skin or edge halos. ");
        return p.toString();
    }
    private static int bound(float x,int a,int b){return Math.max(a,Math.min(b,Math.round(x)));}
    public ProSettings localRecipe(ProSettings current){
        ProSettings p=current.copy();
        p.v[ProSettings.EXP]=bound((.47f-median)*65,-24,26);
        p.v[ProSettings.SHADOW]=bound(8+shadow*45+(backlit()?15:0),0,42);
        p.v[ProSettings.HIGHLIGHT]=-bound(8+clipped*75+Math.max(0,high-.82f)*55,6,42);
        p.v[ProSettings.CONTRAST]=bound((.73f-(high-low))*42,0,18);
        p.v[ProSettings.VIBRANCE]=bound((.26f-saturation)*85,0,22);
        p.v[ProSettings.DENOISE]=bound(noise*1400,0,46);
        p.v[ProSettings.SHARP]=noise>.025f?5:12;p.v[ProSettings.CLARITY]=8;p.v[ProSettings.CINEMA]=9;
        p.skinProtect=true;return p;
    }
}
