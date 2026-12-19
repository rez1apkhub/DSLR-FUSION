package com.rez1.dslrfusion;

import android.content.Context;
import android.graphics.*;
import android.view.*;

/** Renders bounded preview bitmaps; does not change or export the originals. */
final class ResultPreviewView extends View {
    static final int AFTER=0, BEFORE=1, COMPARE=2;
    private final Bitmap original,edited;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF dest=new RectF();
    private final GestureDetector taps;
    private final ScaleGestureDetector pinch;
    private int mode=AFTER;
    private float zoom=1,panX,panY,divider=.5f,lastX,lastY;
    private boolean dragging,scaled;
    private final float density;
    private java.util.function.Consumer<Float> onDivider;
    ResultPreviewView(Context context,Bitmap original,Bitmap edited){
        super(context);
        this.original=original;this.edited=edited;
        density=getResources().getDisplayMetrics().density;
        setBackgroundColor(0xff090d19);
        setContentDescription("Edited photo preview. Pinch or double tap to zoom.");
        setClickable(true);
        pinch=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){
                scaled=true;
                float old=zoom;
                zoom=PreviewMath.clamp(zoom*d.getScaleFactor(),1f,4f);
                if(zoom<=1){panX=panY=0;}else if(old>0){
                    // Preserve the focal point relative to the displayed image.
                    float scale=zoom/old,cx=getWidth()/2f,cy=getHeight()/2f;
                    panX=(panX+cx-d.getFocusX())*scale-(cx-d.getFocusX());
                    panY=(panY+cy-d.getFocusY())*scale-(cy-d.getFocusY());
                    clampPan();
                }
                invalidate();return true;
            }
        });
        taps=new GestureDetector(context,new GestureDetector.SimpleOnGestureListener(){
            @Override public boolean onDown(MotionEvent e){return true;}
            @Override public boolean onDoubleTap(MotionEvent e){if(mode!=COMPARE){zoom=zoom>1?1:2.5f;panX=panY=0;invalidate();}return true;}
            @Override public boolean onSingleTapConfirmed(MotionEvent e){performClick();return true;}
        });
    }
    void setMode(int selected){
        mode=selected;zoom=1;panX=panY=0;
        setContentDescription(selected==COMPARE?"Before and after comparison. Drag divider or use the slider.":selected==BEFORE?"Original photo. Pinch or double tap to zoom.":"Edited photo. Pinch or double tap to zoom.");
        invalidate();
    }
    void setDivider(float value){divider=PreviewMath.clamp(value,0,1);invalidate();}
    void onDividerChanged(java.util.function.Consumer<Float> listener){onDivider=listener;}
    private Bitmap shown(){return mode==BEFORE?original:edited;}
    private void clampPan(){
        Bitmap b=shown();if(b==null)return;
        float base=Math.min(getWidth()/(float)b.getWidth(),getHeight()/(float)b.getHeight())*zoom;
        float maxX=Math.max(0,(b.getWidth()*base-getWidth())/2);
        float maxY=Math.max(0,(b.getHeight()*base-getHeight())/2);
        panX=PreviewMath.clamp(panX,-maxX,maxX);panY=PreviewMath.clamp(panY,-maxY,maxY);
    }
    private void drawImage(Canvas c,Bitmap b,float z,float x,float y){
        if(b==null||b.isRecycled())return;
        float[] f=PreviewMath.fit(b.getWidth(),b.getHeight(),getWidth(),getHeight(),z,x,y);
        dest.set(f[0],f[1],f[2],f[3]);paint.setColor(Color.WHITE);
        c.drawBitmap(b,null,dest,paint);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        c.drawColor(0xff090d19);
        if(mode==COMPARE){
            float split=getWidth()*divider;
            int save=c.save();c.clipRect(0,0,split,getHeight());drawImage(c,original,1,0,0);c.restoreToCount(save);
            save=c.save();c.clipRect(split,0,getWidth(),getHeight());drawImage(c,edited,1,0,0);c.restoreToCount(save);
            paint.setColor(0xffe9faff);paint.setStrokeWidth(2*density);c.drawLine(split,0,split,getHeight(),paint);
            paint.setColor(0xff1c3f65);c.drawCircle(split,getHeight()/2f,17*density,paint);
            paint.setColor(Color.WHITE);paint.setStrokeWidth(2*density);
            float y=getHeight()/2f; c.drawLine(split-9*density,y,split-3*density,y-5*density,paint);c.drawLine(split-9*density,y,split-3*density,y+5*density,paint);
            c.drawLine(split+9*density,y,split+3*density,y-5*density,paint);c.drawLine(split+9*density,y,split+3*density,y+5*density,paint);
            drawLabel(c,"BEFORE",8*density,8*density);
            paint.setTextSize(11*density);
            drawLabel(c,"AFTER",getWidth()-paint.measureText("AFTER")-20*density,8*density);
        }else drawImage(c,shown(),zoom,panX,panY);
    }
    private void drawLabel(Canvas c,String s,float x,float y){
        paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(11*density);
        float w=paint.measureText(s)+12*density,h=23*density;
        paint.setColor(0xbd111d32);c.drawRoundRect(x,y,x+w,y+h,7*density,7*density,paint);
        paint.setColor(Color.WHITE);c.drawText(s,x+6*density,y+15*density,paint);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(mode==COMPARE){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN||e.getActionMasked()==MotionEvent.ACTION_MOVE){
                divider=PreviewMath.divider(e.getX(),getWidth());if(onDivider!=null)onDivider.accept(divider);invalidate();return true;
            }if(e.getActionMasked()==MotionEvent.ACTION_UP){performClick();return true;}return true;
        }
        pinch.onTouchEvent(e);taps.onTouchEvent(e);
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:lastX=e.getX();lastY=e.getY();scaled=false;dragging=true;break;
            case MotionEvent.ACTION_POINTER_DOWN: scaled=true;break;
            case MotionEvent.ACTION_MOVE:
                if(dragging&&!scaled&&!pinch.isInProgress()&&e.getPointerCount()==1&&zoom>1){panX+=e.getX()-lastX;panY+=e.getY()-lastY;clampPan();invalidate();}
                lastX=e.getX();lastY=e.getY();break;
            case MotionEvent.ACTION_POINTER_UP: scaled=true;break;
            case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_UP:dragging=false;break;
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
