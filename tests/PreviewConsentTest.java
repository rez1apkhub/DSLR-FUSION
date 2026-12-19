import com.rez1.dslrfusion.PreviewMath;
import com.rez1.dslrfusion.ConsentPolicy;
public class PreviewConsentTest {
 private static int checks;
 private static void expect(boolean test,String name){checks++;if(!test)throw new AssertionError(name);}
 private static boolean near(float a,float b){return Math.abs(a-b)<.001;}
 public static void main(String[] args){
  float[] p=PreviewMath.fit(200,400,400,400,1,0,0);
  expect(near(p[0],100)&&near(p[1],0)&&near(p[2],300)&&near(p[3],400),"fit portrait, no stretching");
  p=PreviewMath.fit(400,200,400,400,1,100,100);
  expect(near(p[0],0)&&near(p[1],100)&&near(p[2],400)&&near(p[3],300),"fit landscape ignores pan when unzoomed");
  p=PreviewMath.fit(400,400,400,400,2,10000,-10000);
  expect(near(p[0],0)&&near(p[1],-400)&&near(p[2],800)&&near(p[3],400),"zoom and pan clamped");
  expect(near(PreviewMath.divider(-20,400),0)&&near(PreviewMath.divider(500,400),1)&&near(PreviewMath.divider(100,400),.25f),"divider bounds");
  expect(near(PreviewMath.divider(1,0),.5f),"unmeasured divider fallback");
  expect(PreviewMath.fit(0,1,400,400,1,0,0)[2]==0,"invalid source bounds");
  String u="https://private.example/edit", t="private-backend-token-123456";
  String grant=ConsentPolicy.fingerprint(u,t);
  expect(grant.length()==64&&!grant.contains(t),"only fingerprint stored");
  expect(ConsentPolicy.allowed(grant,u,t),"matching grant");
  expect(!ConsentPolicy.allowed("",u,t),"no approval by default");
  expect(!ConsentPolicy.allowed(grant,"https://other.example/edit",t),"server changes invalidate grant");
  expect(!ConsentPolicy.allowed(grant,u,t+"changed"),"token changes invalidate grant");
  expect(!ConsentPolicy.allowed(grant,u,""),"missing token invalidates grant");
  expect(!ConsentPolicy.allowed("", "",""),"empty grant never authorizes");
  System.out.println(checks+" Preview and consent assertions passed");
 }
}
