package com.rez1.dslrfusion;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public final class HomeActivity extends Activity {
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,float size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private GradientDrawable glass(int a,int b,int rim){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b,0xff10182b});d.setCornerRadius(dp(24));d.setStroke(dp(1),rim);return d;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private void add(LinearLayout l,View v,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);l.addView(v,p);}
    private View studio(String icon,String title,String desc,String tag,int a,int b,int rim,Class<?> target){
        LinearLayout tile=col();tile.setPadding(dp(22),dp(19),dp(22),dp(19));tile.setBackground(FusionGlass.surface(a,b,rim,dp(24),dp(1),true));tile.setElevation(dp(8));
        TextView label=text(icon,30,rim);add(tile,label,0);
        TextView heading=text(title,21,Color.WHITE);heading.setShadowLayer(dp(3),0,dp(1),rim);heading.setTypeface(null,Typeface.BOLD);add(tile,heading,5);
        add(tile,text(desc,14,0xffe5eafa),7);
        TextView action=text(tag+"   ›",13,rim);action.setTypeface(null,Typeface.BOLD);add(tile,action,15);
        tile.setClickable(true);tile.setFocusable(true);tile.setContentDescription(title+", "+desc);
        tile.setOnClickListener(v->startActivity(new Intent(this,target)));
        return tile;
    }
    @Override public void onCreate(Bundle state){super.onCreate(state);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout root=col();root.setPadding(dp(18),dp(20),dp(18),dp(18));root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff253963,0xff111528,0xff361b52,0xff0a2531}));scroll.addView(root);setContentView(scroll);
        LinearLayout brand=new LinearLayout(this);brand.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.brand);brand.addView(logo,new LinearLayout.LayoutParams(dp(78),dp(78)));
        LinearLayout title=col();title.setPadding(dp(14),0,0,0);TextView name=text("DSLR FUSION",25,Color.WHITE);name.setTypeface(null,Typeface.BOLD);title.addView(name);title.addView(text("DUAL STUDIO PRO  •  V11.0",12,0xffb6ccf3));brand.addView(title,new LinearLayout.LayoutParams(0,-2,1));add(root,brand,0);
        add(root,studio("✦","AUTO AI ENHANCEMENT","One tap · Professional DSLR enhancement with your Master Prompt or a custom prompt.","Internet required",0xff60388d,0xff3a397b,0xffd3b4ff,MainActivity.class),19);
        add(root,studio("◉","MANUAL PRO EDITOR","Professional color, lighting, people-aware bokeh, live preview and 4K export. Photos stay on your device.","Works without internet",0xff156c58,0xff2d4d78,0xff8fffdb,OfflineProActivity.class),16);
        View spacer=new View(this);root.addView(spacer,new LinearLayout.LayoutParams(-1,0,1));
        TextView credit=text("Developed by Md. Rezwanul Islam",12,0xff39ff14);credit.setGravity(Gravity.END);credit.setTypeface(null,Typeface.BOLD_ITALIC);credit.setShadowLayer(dp(3),0,0,0xff39ff14);add(root,credit,18);
    }
}
