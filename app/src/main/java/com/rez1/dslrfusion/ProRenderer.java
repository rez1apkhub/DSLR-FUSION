package com.rez1.dslrfusion;
import android.graphics.*;

/** Bounded bitmap pipeline. Uses a low-resolution matte transformed with the same photo geometry. */
final class ProRenderer {
    static Bitmap render(Bitmap source,ProSettings s,int edge){return render(source,s,edge,null);}
    static Bitmap render(Bitmap source,ProSettings s,int edge,PersonMask mask){
        ProGeometry.Plan p=ProGeometry.plan(source.getWidth(),source.getHeight(),s,edge);
        Bitmap out=Bitmap.createBitmap(p.width,p.height,Bitmap.Config.ARGB_8888);
        try{
            Canvas c=new Canvas(out);c.drawColor(Color.WHITE);
            geometry(c,s,p,source.getWidth(),source.getHeight());c.drawBitmap(source,null,new RectF(0,0,source.getWidth(),source.getHeight()),new Paint(Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG));
            if(!s.neutralPixels())adjust(out,s,source.getWidth(),source.getHeight(),p,mask);return out;
        }catch(RuntimeException|Error e){out.recycle();throw e;}
    }
    private static void geometry(Canvas c,ProSettings s,ProGeometry.Plan p,int sw,int sh){
        float w=p.width,h=p.height;
        float hx=Math.abs(s.v[ProSettings.KEYSTONE_X])/100f*.24f*w,vy=Math.abs(s.v[ProSettings.KEYSTONE_Y])/100f*.24f*h;
        if(hx>0||vy>0){
            float l=s.v[ProSettings.KEYSTONE_X]>0?hx:0,r=s.v[ProSettings.KEYSTONE_X]<0?hx:0,t=s.v[ProSettings.KEYSTONE_Y]>0?vy:0,b=s.v[ProSettings.KEYSTONE_Y]<0?vy:0;
            Matrix warp=new Matrix();if(warp.setPolyToPoly(new float[]{0,0,w,0,w,h,0,h},0,new float[]{-l,-t,w+r,-b,w+l,h+b,-r,h+t},0,4))c.concat(warp);
        }
        c.translate(w/2,h/2);c.scale((float)(w/p.cropWidth)*(s.flipX?-1:1),(float)(h/p.cropHeight)*(s.flipY?-1:1));c.translate(-(float)p.offsetX,-(float)p.offsetY);
        c.rotate(s.rotation*90f);c.translate(-sw/2f,-sh/2f);
    }
    private static PersonMask transformed(PersonMask mask,ProSettings s,ProGeometry.Plan p,int sw,int sh,int w,int h){
        Bitmap m=null,result=null;
        try{
            int[] pixels=new int[mask.width*mask.height];for(int y=0;y<mask.height;y++)for(int x=0;x<mask.width;x++){int a=Math.round(mask.at(x,y)*255);pixels[y*mask.width+x]=0xff000000|(a<<16)|(a<<8)|a;}
            m=Bitmap.createBitmap(pixels,mask.width,mask.height,Bitmap.Config.ARGB_8888);result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(result);c.drawColor(Color.BLACK);c.scale(w/(float)p.width,h/(float)p.height);geometry(c,s,p,sw,sh);
            c.drawBitmap(m,null,new RectF(0,0,sw,sh),new Paint(Paint.FILTER_BITMAP_FLAG));
            int[] raw=new int[w*h];result.getPixels(raw,0,w,0,0,w,h);float[] values=new float[raw.length];for(int i=0;i<raw.length;i++)values[i]=(raw[i]&255)/255f;
            return new PersonMask(w,h,values);
        }finally{if(m!=null)m.recycle();if(result!=null)result.recycle();}
    }
    private static void adjust(Bitmap b,ProSettings s,int sw,int sh,ProGeometry.Plan p,PersonMask sourceMask){
        int w=b.getWidth(),h=b.getHeight();int[] grid=PixelEngine.dimensions(w,h,Math.min(384,Math.max(w,h)));int bw=grid[0],bh=grid[1];
        PersonMask matte=s.personMode&&sourceMask!=null?transformed(sourceMask,s,p,sw,sh,bw,bh):null;
        float softness=s.v[ProSettings.FEATHER]/100f;
        int[] blurred=null;float[] exclusion=null;
        if(s.v[ProSettings.BLUR]>0){
            Bitmap low=Bitmap.createScaledBitmap(b,bw,bh,true);int[] small=new int[bw*bh];low.getPixels(small,0,bw,0,0,bw,bh);if(low!=b)low.recycle();
            int radius=Math.max(1,Math.round(s.v[ProSettings.BLUR]/100f*17));
            if(matte!=null){
                exclusion=new float[bw*bh];for(int y=0;y<bh;y++)for(int x=0;x<bw;x++){
                    float q=0;for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)q=Math.max(q,matte.at(Math.max(0,Math.min(bw-1,x+dx)),Math.max(0,Math.min(bh-1,y+dy))));
                    exclusion[y*bw+x]=PersonMask.foreground(q,softness);
                }
                blurred=ProEngine.backgroundBlur(small,exclusion,bw,bh,radius);
            }else blurred=ProEngine.blurGrid(small,bw,bh,radius);
        }
        ProEngine.Processor proc=new ProEngine.Processor(s);
        int[] prev=new int[w],cur=new int[w],next=new int[w],out=new int[w];b.getPixels(cur,0,w,0,0,w,1);System.arraycopy(cur,0,prev,0,w);
        float aspect=w/(float)h;
        for(int y=0;y<h;y++){
            if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Render interrupted");
            if(y+1<h)b.getPixels(next,0,w,0,y+1,w,1);else System.arraycopy(cur,0,next,0,w);
            float fy=h<=1?.5f:y/(float)(h-1);
            for(int x=0;x<w;x++){
                float fx=w<=1?.5f:x/(float)(w-1);int blur=blurred==null?cur[x]:sample(blurred,bw,bh,fx,fy);
                float fg=matte==null?-1:PersonMask.foreground(matte.sample(fx,fy),softness);
                out[x]=proc.pixel(cur[x],cur[Math.max(0,x-1)],cur[Math.min(w-1,x+1)],prev[x],next[x],blur,fx,fy,aspect,fg);
            }
            b.setPixels(out,0,w,0,y,w,1);int[] swap=prev;prev=cur;cur=next;next=swap;
        }
    }
    private static int sample(int[] p,int w,int h,float x,float y){
        float xx=x*(w-1),yy=y*(h-1);int a=(int)xx,b=(int)yy,aa=Math.min(w-1,a+1),bb=Math.min(h-1,b+1);
        return ProEngine.mixPixel(ProEngine.mixPixel(p[b*w+a],p[b*w+aa],xx-a),ProEngine.mixPixel(p[bb*w+a],p[bb*w+aa],xx-a),yy-b);
    }
}
