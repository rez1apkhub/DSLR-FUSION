package com.rez1.dslrfusion;
import java.util.Arrays;

/** Immutable-by-copy edit recipe. Original pixels are never replaced. */
public final class ProSettings {
    public static final int EXP=0,BRIGHT=1,CONTRAST=2,HIGHLIGHT=3,SHADOW=4,HDR=5,WHITE=6,BLACK=7,
      SAT=8,VIBRANCE=9,TEMP=10,TINT=11,HUE=12,HSL_SAT=13,HSL_LIGHT=14,
      DENOISE=15,SHARP=16,CLARITY=17,BLUR=18,FOCUS_X=19,FOCUS_Y=20,FOCUS_SIZE=21,FEATHER=22,
      VIGNETTE=23,FADE=24,MONO=25,CINEMA=26,KEYSTONE_X=27,KEYSTONE_Y=28;
    public static final int CURVE_BASE=29,RELIGHT=41,BG_EXPOSURE=42,DEHAZE=43,CROP_X=44,CROP_Y=45,HSL_BASE=46,COUNT=67;
    public static final double[] RATIOS={0,1,4d/5,9d/16,16d/9,9d/20,3d/2,2d/3};
    public static final String[] PRESETS={"Original","Cinematic","Natural portrait","Studio light","Night clean","HDR landscape","Golden hour","Film","Black & white","Vivid"};
    public final int[] v=new int[COUNT];
    public boolean skinProtect=true,flipX=false,flipY=false,personMode=false;
    public int rotation=0,crop=0,hslTarget=0;
    public ProSettings(){v[FOCUS_X]=50;v[FOCUS_Y]=45;v[FOCUS_SIZE]=36;v[FEATHER]=50;}
    public ProSettings copy(){ProSettings p=new ProSettings();System.arraycopy(v,0,p.v,0,COUNT);p.skinProtect=skinProtect;p.flipX=flipX;p.flipY=flipY;p.rotation=rotation;p.crop=crop;p.hslTarget=hslTarget;p.personMode=personMode;return p;}
    public boolean same(ProSettings p){return p!=null&&Arrays.equals(v,p.v)&&skinProtect==p.skinProtect&&flipX==p.flipX&&flipY==p.flipY&&rotation==p.rotation&&crop==p.crop&&hslTarget==p.hslTarget&&personMode==p.personMode;}
    public boolean neutralPixels(){for(int i=0;i<COUNT;i++){if(i>=FOCUS_X&&i<=FEATHER||i==KEYSTONE_X||i==KEYSTONE_Y||i==CROP_X||i==CROP_Y)continue;if(v[i]!=0)return false;}return true;}
    public double cropRatio(){return RATIOS[Math.max(0,Math.min(RATIOS.length-1,crop))];}
    public int hslIndex(int channel,int component){return channel==0?HUE+component:HSL_BASE+(channel-1)*3+component;}
    public int curveIndex(int channel,int point){return CURVE_BASE+channel*3+point;}
    public static ProSettings preset(int id,ProSettings current){
        ProSettings p=new ProSettings();
        // Keep framing and focus while replacing color/detail settings.
        p.rotation=current.rotation;p.crop=current.crop;p.flipX=current.flipX;p.flipY=current.flipY;
        for(int i=FOCUS_X;i<=FEATHER;i++)p.v[i]=current.v[i];
        p.v[KEYSTONE_X]=current.v[KEYSTONE_X];p.v[KEYSTONE_Y]=current.v[KEYSTONE_Y];p.skinProtect=current.skinProtect;p.personMode=current.personMode;p.v[CROP_X]=current.v[CROP_X];p.v[CROP_Y]=current.v[CROP_Y];
        switch(id){
            case 1:p.v[CONTRAST]=18;p.v[HIGHLIGHT]=-24;p.v[SHADOW]=13;p.v[VIBRANCE]=15;p.v[CINEMA]=35;p.v[VIGNETTE]=16;p.v[CLARITY]=12;p.v[DENOISE]=18;break;
            case 2:p.v[EXP]=10;p.v[HIGHLIGHT]=-12;p.v[SHADOW]=16;p.v[VIBRANCE]=8;p.v[TEMP]=6;p.v[DENOISE]=22;p.v[SHARP]=10;break;
            case 3:p.v[EXP]=17;p.v[CONTRAST]=12;p.v[HIGHLIGHT]=-18;p.v[SHADOW]=18;p.v[WHITE]=9;p.v[DENOISE]=18;p.v[SHARP]=14;break;
            case 4:p.v[EXP]=24;p.v[SHADOW]=36;p.v[HIGHLIGHT]=-32;p.v[DENOISE]=52;p.v[TEMP]=-6;p.v[SHARP]=12;break;
            case 5:p.v[HDR]=58;p.v[VIBRANCE]=29;p.v[CLARITY]=24;p.v[HIGHLIGHT]=-16;p.v[SHADOW]=12;p.v[SHARP]=13;break;
            case 6:p.v[TEMP]=28;p.v[VIBRANCE]=18;p.v[HIGHLIGHT]=-20;p.v[SHADOW]=10;p.v[VIGNETTE]=10;break;
            case 7:p.v[FADE]=23;p.v[CONTRAST]=9;p.v[TEMP]=10;p.v[SAT]=-14;p.v[VIGNETTE]=16;break;
            case 8:p.v[MONO]=100;p.v[CONTRAST]=21;p.v[CLARITY]=18;p.skinProtect=false;break;
            case 9:p.v[VIBRANCE]=32;p.v[SAT]=12;p.v[CONTRAST]=13;p.v[SHARP]=10;break;
        }return p;
    }
}
