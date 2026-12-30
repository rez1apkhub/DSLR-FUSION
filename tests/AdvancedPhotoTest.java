import com.rez1.dslrfusion.*;
import java.util.Arrays;
public final class AdvancedPhotoTest {
    static int n;static void check(boolean ok,String name){n++;if(!ok)throw new AssertionError(name);}
    static int gray(int x){return 0xff000000|(x<<16)|(x<<8)|x;}
    static int r(int p){return (p>>16)&255;}static int b(int p){return p&255;}
    static int[] solid(int w,int h,int p){int[] a=new int[w*h];Arrays.fill(a,p);return a;}
    public static void main(String[] args){
        int w=100,h=100;
        PhotoAnalysis dark=PhotoAnalysis.analyze(solid(w,h,gray(55)),w,h),bright=PhotoAnalysis.analyze(solid(w,h,gray(235)),w,h);
        check(dark.median<bright.median,"Dark versus bright analysis");check(dark.shadow>.99,"Dark pixels");check(bright.shadow==0,"Bright pixels");
        int[] back=solid(w,h,gray(242));for(int y=21;y<80;y++)for(int x=21;x<80;x++)back[y*w+x]=gray(64);
        PhotoAnalysis report=PhotoAnalysis.analyze(back,w,h);check(report.backlit(),"Backlit detection");
        String master="Original Master Prompt";String prompt=report.masterPrompt(master,1);
        check(prompt.startsWith(master+"\n\n"),"Master prompt remains first and verbatim");check(prompt.contains("selective fill light"),"Adaptive relighting guidance");check(prompt.contains("identity")&&prompt.contains("exact expression"),"Identity constraint");
        check(!dark.masterPrompt(master,0).equals(bright.masterPrompt(master,0)),"Image-specific prompt");check(!dark.masterPrompt(master,0).equals(dark.masterPrompt(master,2)),"Strength selection");
        PhotoAnalysis clip=PhotoAnalysis.analyze(solid(w,h,gray(255)),w,h);check(clip.clipped==1&&clip.masterPrompt(master,1).contains("Tame bright"),"Highlight guidance");
        ProSettings s=new ProSettings();s.rotation=1;s.crop=2;s.v[ProSettings.CROP_X]=40;s.personMode=true;
        ProSettings recipe=dark.localRecipe(s);check(recipe.v[ProSettings.EXP]>bright.localRecipe(s).v[ProSettings.EXP],"Adaptive local exposure");
        check(recipe.rotation==1&&recipe.crop==2&&recipe.v[ProSettings.CROP_X]==40&&recipe.personMode,"Local auto preserves framing and mask");
        check(recipe.v[ProSettings.SHADOW]>0&&recipe.v[ProSettings.HIGHLIGHT]<0,"Adaptive tones");
        ProSettings c=new ProSettings();c.crop=1;c.v[ProSettings.CROP_X]=100;ProGeometry.Plan p=ProGeometry.plan(4000,2000,c,3840);
        check(p.width==3840&&p.height==3840&&p.offsetX==1000,"Crop position");
        c.v[ProSettings.CROP_X]=-100;check(ProGeometry.plan(4000,2000,c,3840).offsetX==-1000,"Crop opposite");
        check(c.neutralPixels(),"Geometry does not change pixel flags");
        c.v[c.hslIndex(1,1)]=-80;c.v[c.hslIndex(6,2)]=60;c.skinProtect=false;
        check(c.copy().same(c),"HSL independent state copied");check(!c.neutralPixels(),"Band adjustments activate engine");
        ProEngine.Processor processor=new ProEngine.Processor(c);
        int red=0xffff0000,blue=0xff0000bb;
        int rr=processor.pixel(red,red,red,red,red,red,.5f,.5f,1);int bb=processor.pixel(blue,blue,blue,blue,blue,blue,.5f,.5f,1);
        check(r(rr)<255&&b(rr)>0,"Red band independently desaturated");check(b(bb)>b(blue),"Blue light independently lifted");
        PersonMask mask=new PersonMask(2,2,new float[]{0,1,0,1});check(Math.abs(mask.sample(.5f,.5f)-.5f)<.001,"Matte bilinear sample");
        check(PersonMask.foreground(0,.5f)==0&&PersonMask.foreground(1,.5f)==1,"Matte extremes");check(!new PersonMask(10,10,new float[100]).hasPerson(),"Empty mask rejected");
        float[] people=new float[100];Arrays.fill(people,0,25,.95f);check(new PersonMask(10,10,people).hasPerson(),"Confident area detected");
        int[] pixels={0xff0000ff,0xffff0000,0xffff0000};float[] fg={0,1,1};
        int[] blur=ProEngine.backgroundBlur(pixels,fg,3,1,2);check(blur[0]==0xff0000ff,"No foreground red spill into blue background");
        ProSettings selective=new ProSettings();selective.v[ProSettings.RELIGHT]=60;selective.v[ProSettings.BG_EXPOSURE]=-20;selective.personMode=true;
        ProEngine.Processor proc=new ProEngine.Processor(selective);int v=gray(95);
        check(r(proc.pixel(v,v,v,v,v,v,.5f,.5f,1,1))>95,"Subject relit");check(r(proc.pixel(v,v,v,v,v,v,.5f,.5f,1,0))<95,"Background dimmed");
        check(proc.pixel(v,v,v,v,v,v,.5f,.5f,1,-1)==v,"No mask no selective relight");
        ProSettings lens=new ProSettings();lens.v[ProSettings.BLUR]=100;
        proc=new ProEngine.Processor(lens);check(proc.pixel(v,v,v,v,v,gray(180),.1f,.1f,1,1)==v,"Matte protected foreground");
        check(r(proc.pixel(v,v,v,v,v,gray(180),.5f,.5f,1,0))==180,"Matte background receives blur");
        int low=ExportPlan.safeInputEdge(6000,6000,3840,3840,128,6000),higher=ExportPlan.safeInputEdge(6000,6000,3840,3840,256,6000);
        check(low<higher&&low>1000,"Lower heap reduces input size");check(higher<=6000,"Input cannot exceed source or limit");
        check(ExportPlan.nearestInputEdge(6000,4000,2250,4000,3840)==5760,"Crop-aware source sampling");
        System.out.println(n+" AdvancedPhoto assertions passed");
    }
}
