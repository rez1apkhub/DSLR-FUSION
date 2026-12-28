import com.rez1.dslrfusion.*;
public class OfflineProTest {
    private static int n=0;
    static void check(boolean b,String description){n++;if(!b)throw new AssertionError(description);}
    static int pixel(ProSettings s,int p){return new ProEngine.Processor(s).pixel(p,p,p,p,p,p,.5f,.45f,1);}
    static int r(int p){return (p>>16)&255;}static int g(int p){return (p>>8)&255;}static int b(int p){return p&255;}
    public static void main(String[] args){
        ProSettings s=new ProSettings(),c=s.copy();
        check(s.neutralPixels(),"Default neutral");check(c.same(s),"Copy equals");
        c.v[ProSettings.EXP]=30;check(!c.same(s)&&s.v[ProSettings.EXP]==0,"Independent recipe");
        c.rotation=1;c.crop=2;c.flipX=true;ProSettings preset=ProSettings.preset(1,c);
        check(preset.rotation==1&&preset.crop==2&&preset.flipX,"Preset keeps framing");
        check(preset.v[ProSettings.CINEMA]>0,"Preset applies cinematic color");
        EditHistory h=new EditHistory(s);h.commit(c);h.commit(preset);check(h.canUndo(),"Undo available");
        check(h.undo().same(c),"Undo restores previous");check(h.redo().same(preset),"Redo restores recipe");
        h.undo();h.commit(s);check(!h.canRedo(),"A new edit clears redo");check(h.undo().same(c),"New branch retained");
        int neutral=0xff829abc;check(pixel(s,neutral)==neutral,"Neutral exact original");
        check(r(pixel(c,neutral))>r(neutral),"Exposure raises red");
        c=new ProSettings();c.skinProtect=false;c.v[ProSettings.MONO]=100;int gray=pixel(c,neutral);check(r(gray)==g(gray)&&g(gray)==b(gray),"Black and white");
        c=new ProSettings();c.v[c.curveIndex(1,1)]=35;int red=pixel(c,0xff808080);check(r(red)>g(red)&&g(red)==b(red),"Independent RGB curve");
        check(Math.abs(ProEngine.curve(.5f,0,0,0)-.5f)<.001f,"Neutral tone curve");
        check(ProEngine.curve(.5f,0,30,0)>.5f,"Curve midtone lift");
        check(ProEngine.hslEdit(0xff0000ff,50,0,0,1)==0xff0000ff,"HSL target excludes blue for red");
        check(ProEngine.hslEdit(0xffff0000,50,0,0,1)!=0xffff0000,"HSL target changes red");
        check(ProEngine.focusMask(.5f,.45f,1,s)==0,"Focus center sharp");
        check(ProEngine.focusMask(0,0,1,s)>.9f,"Far edge blurred");
        c=new ProSettings();c.rotation=1;ProGeometry.Plan p=ProGeometry.plan(1600,900,c,3840);
        check(p.width==2160&&p.height==3840,"Rotated 4K");
        c.crop=2;p=ProGeometry.plan(1600,900,c,3840);
        check(p.width==3072&&p.height==3840,"4:5 4K crop");
        check(ProGeometry.focus(10,10,200,200,200,100)==null,"Reject focus in letterbox");
        float[] f=ProGeometry.focus(100,100,200,200,200,100);check(f!=null&&Math.abs(f[0]-.5)<.001&&Math.abs(f[1]-.5)<.001,"Focus mapped");
        int[] grid=ProEngine.blurGrid(new int[]{0xff000000,0xffffffff,0xff000000},3,1,1);
        check(grid.length==3&&r(grid[0])>0&&r(grid[1])<255,"Blur grid smooths");
        s=new ProSettings();s.skinProtect=false;s.v[ProSettings.DENOISE]=100;
        int noisy=0xff929292,flat=0xff7d7d7d;int denoise=new ProEngine.Processor(s).pixel(noisy,flat,flat,flat,flat,noisy,.5f,.5f,1);
        check(r(denoise)<r(noisy)&&r(denoise)>=r(flat),"Denoise reduces isolated variation");
        System.out.println(n+" Offline Pro assertions passed");
    }
}
