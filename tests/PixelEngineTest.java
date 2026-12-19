import com.rez1.dslrfusion.PixelEngine;
public class PixelEngineTest {
 public static void main(String[] args) {
  int[] s=PixelEngine.dimensions(1920,1080,3840);
  if(s[0]!=3840||s[1]!=2160)throw new AssertionError("Landscape 4K");
  s=PixelEngine.dimensions(1080,2400,3840);
  if(s[0]!=1728||s[1]!=3840)throw new AssertionError("Wallpaper ratio");
  int p=0xffb87554;
  if(PixelEngine.pixel(p,p,p,p,p,0,0,true)!=p)throw new AssertionError("Identity at zero");
  int edge=0xff000000;
  if(PixelEngine.pixel(edge,0xffffffff,edge,edge,edge,0,1,true)!=0xffffffff)throw new AssertionError("Edge preservation");
  int flat=0xff797979, noisy=0xff858585;
  int den=PixelEngine.pixel(flat,noisy,flat,flat,flat,0,1,false);
  if((den&255)>=133)throw new AssertionError("Noise reduction");
  System.out.println("5 PixelEngine assertions passed");
 }
}
