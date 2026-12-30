package com.rez1.dslrfusion;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.Drawable;
import android.content.res.ColorStateList;
/** Shared luminous glass surface with shaded base, specular top edge, and touch feedback. */
final class FusionGlass {
    static Drawable surface(int a,int b,int rim,int radius,int stroke,boolean interactive){
        GradientDrawable base=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b,0xff101629});
        base.setCornerRadius(radius);base.setStroke(Math.max(1,stroke),rim);
        GradientDrawable glint=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x36ffffff,0x06ffffff,0x00000000,0x18000000});
        glint.setCornerRadius(radius);
        LayerDrawable layers=new LayerDrawable(new Drawable[]{base,glint});
        return interactive?new RippleDrawable(ColorStateList.valueOf(0x44ffffff),layers,null):layers;
    }
}
