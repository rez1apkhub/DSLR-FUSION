package com.rez1.dslrfusion;
import android.graphics.*;

/** Android bitmap adapter: one output bitmap, three scan lines and a small blur grid. */
final class ProRenderer {
    private ProRenderer(){}
    static Bitmap render(Bitmap source,ProSettings s,int edge){
        ProGeometry.Plan plan=ProGeometry.plan(source.getWidth(),source.getHeight(),s,edge);
        Bitmap out=Bitmap.createBitmap(plan.width,plan.height,Bitmap.Config.ARGB_8888);
        try{
            Canvas c=new Canvas(out);c.drawColor(Color.WHITE);
            float w=plan.width,h=plan.height;
            float hx=Math.abs(s.v[ProSettings.KEYSTONE_X])/100f*.24f*w;
            float vy=Math.abs(s.v[ProSettings.KEYSTONE_Y])/100f*.24f*h;
            if(hx>0||vy>0){
                // Expand the appropriate corners, then clip to the original image canvas.
                float l=s.v[ProSettings.KEYSTONE_X]>0?hx:0,r=s.v[ProSettings.KEYSTONE_X]<0?hx:0;
                float t=s.v[ProSettings.KEYSTONE_Y]>0?vy:0,b=s.v[ProSettings.KEYSTONE_Y]<0?vy:0;
                float[] from={0,0,w,0,w,h,0,h};
                float[] to={-l,-t,w+r,-b,w+l,h+b,-r,h+t};
                Matrix warp=new Matrix();if(warp.setPolyToPoly(from,0,to,0,4))c.concat(warp);
            }
            c.translate(w/2,h/2);
            c.scale((float)(w/plan.cropWidth)*(s.flipX?-1:1),(float)(h/plan.cropHeight)*(s.flipY?-1:1));
            c.rotate(s.rotation*90f);c.translate(-source.getWidth()/2f,-source.getHeight()/2f);
            c.drawBitmap(source,0,0,new Paint(Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG));
            if(!s.neutralPixels())adjust(out,s);
            return out;
        }catch(RuntimeException|Error e){out.recycle();throw e;}
    }
    private static void adjust(Bitmap b,ProSettings s){
        int w=b.getWidth(),h=b.getHeight();
        int[] blurred=null;int bw=0,bh=0;
        if(s.v[ProSettings.BLUR]>0){
            float scale=Math.min(1f,320f/Math.max(w,h));bw=Math.max(1,Math.round(w*scale));bh=Math.max(1,Math.round(h*scale));
            Bitmap low=Bitmap.createScaledBitmap(b,bw,bh,true);int[] small=new int[bw*bh];low.getPixels(small,0,bw,0,0,bw,bh);if(low!=b)low.recycle();
            int radius=Math.max(1,Math.round(s.v[ProSettings.BLUR]/100f*14));
            blurred=ProEngine.blurGrid(small,bw,bh,radius);
        }
        ProEngine.Processor proc=new ProEngine.Processor(s);
        int[] prev=new int[w],cur=new int[w],next=new int[w],out=new int[w];
        b.getPixels(cur,0,w,0,0,w,1);System.arraycopy(cur,0,prev,0,w);
        float aspect=w/(float)h;
        for(int y=0;y<h;y++){
            if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Render interrupted");
            if(y+1<h)b.getPixels(next,0,w,0,y+1,w,1);else System.arraycopy(cur,0,next,0,w);
            float fy=h<=1?.5f:y/(float)(h-1);
            for(int x=0;x<w;x++){
                float fx=w<=1?.5f:x/(float)(w-1);int blur=blurred==null?cur[x]:sample(blurred,bw,bh,fx,fy);
                out[x]=proc.pixel(cur[x],cur[Math.max(0,x-1)],cur[Math.min(w-1,x+1)],prev[x],next[x],blur,fx,fy,aspect);
            }
            b.setPixels(out,0,w,0,y,w,1);int[] swap=prev;prev=cur;cur=next;next=swap;
        }
    }
    private static int sample(int[] p,int w,int h,float x,float y){
        float xx=x*(w-1),yy=y*(h-1);int a=(int)xx,b=(int)yy,aa=Math.min(w-1,a+1),bb=Math.min(h-1,b+1);
        int top=ProEngine.mixPixel(p[b*w+a],p[b*w+aa],xx-a);
        int bottom=ProEngine.mixPixel(p[bb*w+a],p[bb*w+aa],xx-a);
        return ProEngine.mixPixel(top,bottom,yy-b);
    }
}
