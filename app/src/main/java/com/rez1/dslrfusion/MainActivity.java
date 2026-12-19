package com.rez1.dslrfusion;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK=10,SAVE=11, BG=0xff080d1d,WHITE=0xfff3f8ff,CYAN=0xff73eaff,GREEN=0xff39ff14;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout root,offline,online,workspace;
    private ImageView preview;
    private TextView status,dimensions,promptText,amountLabel,noiseLabel;
    private EditText custom,endpoint,token;
    private Button pick,enhance,generate,compare,export,reset,offlineTab,onlineTab;
    private Spinner ratio,format;
    private SeekBar amount,noise;
    private CheckBox protect;
    private ProgressBar progress;
    private Uri original;
    private File generated;
    private Bitmap previewOriginal,previewEdited;
    private boolean editingOnline=false,busy=false,showOriginal=false,edited=false;
    private String master="",currentSourceLabel="";
    private int sourceW,sourceH;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private GradientDrawable glass(int a,int b,int rim,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b,0xff11172e});
        d.setCornerRadius(dp(radius));d.setStroke(dp(1),rim);return d;
    }
    private void pad(View v,int n){v.setPadding(dp(n),dp(n),dp(n),dp(n));}
    private void add(LinearLayout parent,View v,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(v,p);
    }
    private Button button(String name,int a,int b,int rim,Runnable action){
        Button v=new Button(this);v.setText(name);v.setTextColor(WHITE);v.setAllCaps(false);v.setTextSize(14);
        v.setBackground(glass(a,b,rim,16));v.setBackgroundTintList(null);v.setElevation(dp(4));v.setMinHeight(dp(49));v.setOnClickListener(w->action.run());return v;
    }
    private void heading(LinearLayout l,String s){TextView h=text(s,17,CYAN);h.setTypeface(null,Typeface.BOLD);add(l,h,10);}
    private LinearLayout panel(int a,int b,int rim){LinearLayout l=column();pad(l,12);l.setBackground(glass(a,b,rim,20));l.setElevation(dp(4));return l;}
    private void row(LinearLayout l,View... views){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);for(View v:views){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);r.addView(v,p);}add(l,r,9);}
    private Spinner select(String... values){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);s.setAdapter(a);s.setBackground(glass(0xff254166,0xff172742,0xff5f8cbc,11));pad(s,10);return s;}
    private EditText field(String hint,int lines){EditText e=new EditText(this);e.setTextColor(WHITE);e.setHintTextColor(0xff9ab5d8);e.setHint(hint);e.setTextSize(14);e.setMinLines(lines);pad(e,12);e.setBackground(glass(0xff223353,0xff17223c,0xff6980b4,12));return e;}
    @Override public void onCreate(Bundle state){super.onCreate(state);
        try(InputStream in=getAssets().open("master-prompt.txt")){ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] chunk=new byte[1024];int len;while((len=in.read(chunk))!=-1)buf.write(chunk,0,len);master=new String(buf.toByteArray(),StandardCharsets.UTF_8);}catch(Exception e){master="Preserve original identity. Apply conservative cinematic enhancement.";}
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=column();pad(root,12);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff17294e,0xff0a1024,0xff23133b,BG}));
        scroll.addView(root);setContentView(scroll);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);ImageView brand=new ImageView(this);brand.setImageResource(com.rez1.dslrfusion.R.drawable.brand);header.addView(brand,new LinearLayout.LayoutParams(dp(70),dp(70)));
        LinearLayout titles=column();titles.setPadding(dp(12),0,0,0);TextView title=text("DSLR FUSION",24,WHITE);title.setTypeface(null,Typeface.BOLD);titles.addView(title);titles.addView(text("PRO PHOTO STUDIO  •  V5.0",11,0xffaabfea));header.addView(titles);add(root,header,0);
        offlineTab=button("◉  Offline Studio",0xff187c65,0xff174b44,0xff64ffc0,()->switchMode(false)); onlineTab=button("✦  Online AI Studio",0xff7c41b4,0xff482c76,0xffd4a7ff,()->switchMode(true));row(root,offlineTab,onlineTab);
        workspace=panel(0xff263a66,0xff182544,0xff78a7ec);
        pick=button("+  Import photo",0xff226ca3,0xff433c91,0xff74edff,()->pickPhoto());add(workspace,pick,0);
        preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setAdjustViewBounds(false);preview.setBackground(glass(0xff101b32,0xff0b1225,0xff40567e,12));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(255));ip.topMargin=dp(10);workspace.addView(preview,ip);
        dimensions=text("Select a photograph to begin",12,0xffa8bde3);dimensions.setGravity(Gravity.CENTER);add(workspace,dimensions,6);
        compare=button("Original / edited",0xff394b81,0xff253659,0xff9caeff,()->{showOriginal=!showOriginal;display();});reset=button("Reset edit",0xff803965,0xff482947,0xffffa3d9,()->resetPhoto());row(workspace,compare,reset);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminate(true);progress.setVisibility(View.GONE);add(workspace,progress,7);
        status=text("Ready · Offline processing stays on your device",12,0xffb9d4ec);add(workspace,status,7);add(root,workspace,12);
        offline=panel(0xff165d51,0xff1a3447,0xff64ffc0);heading(offline,"Offline Master Prompt");
        TextView intro=text("Your fixed portrait enhancement workflow — no internet.",12,WHITE);add(offline,intro,5);
        promptText=text(master,12,0xffd1f5ef);promptText.setVisibility(View.GONE);add(offline,button("View master prompt",0xff226b65,0xff244b54,0xff90f8e3,()->promptText.setVisibility(promptText.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE)),6);add(offline,promptText,6);
        amountLabel=text("Cinematic enhancement · 65%",13,WHITE);add(offline,amountLabel,9);amount=new SeekBar(this);amount.setMax(100);amount.setProgress(65);add(offline,amount,0);listen(amount,amountLabel,"Cinematic enhancement");
        noiseLabel=text("Noise reduction · 45%",13,WHITE);add(offline,noiseLabel,6);noise=new SeekBar(this);noise.setMax(100);noise.setProgress(45);add(offline,noise,0);listen(noise,noiseLabel,"Noise reduction");
        protect=new CheckBox(this);protect.setText("Gentle skin-tone protection");protect.setTextColor(WHITE);protect.setChecked(true);add(offline,protect,2);
        enhance=button("✦  Auto Enhance",0xff218e68,0xff245f67,0xff74ffac,()->enhance());add(offline,enhance,8);add(root,offline,12);
        online=panel(0xff673278,0xff332454,0xffe4a5ff);heading(online,"Online Custom Prompt");
        add(online,text("Requires internet and a configured HTTPS image-editing server. Your photo and prompt are sent only after confirmation. AI service may charge fees.",12,WHITE),6);
        custom=field("Describe your desired photo edit…",3);custom.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);add(online,custom,8);
        endpoint=field("https://your-server.example/edit",1);endpoint.setSingleLine();endpoint.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);endpoint.setText(getPreferences(MODE_PRIVATE).getString("endpoint",""));add(online,endpoint,8);
        token=field("Server access token (session only)",1);token.setSingleLine();token.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);add(online,token,8);
        generate=button("✦  Apply custom prompt",0xff9e397d,0xff553f9c,0xffe5adff,()->confirmOnline());add(online,generate,8);add(root,online,12);
        LinearLayout exp=panel(0xff67421e,0xff342a51,0xffffce76);heading(exp,"4K export");
        add(exp,text("Crop / wallpaper ratio",12,WHITE),4);ratio=select("Original aspect ratio","Social 4:5","Square 1:1","Story 9:16","Phone wallpaper 9:20","Landscape 16:9");add(exp,ratio,4);
        add(exp,text("File format",12,WHITE),9);format=select("JPG · 100%","PNG · lossless","WEBP · 100%");add(exp,format,4);
        export=button("↓  Download 4K photo",0xff9b6329,0xff365a93,0xffffd780,()->savePicker());add(exp,export,10);
        add(exp,text("3840-pixel long edge · center crop · no watermark. Enlarging cannot recover lost original detail.",12,0xffedd8b7),7);add(root,exp,12);
        TextView credit=text("Developed by Rez1",12,GREEN);credit.setGravity(Gravity.END);credit.setTypeface(null,Typeface.BOLD_ITALIC);credit.setShadowLayer(dp(5),0,dp(1),GREEN);add(root,credit,12);
        switchMode(false);refresh();
    }
    private void listen(SeekBar bar,TextView label,String name){bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int x,boolean user){label.setText(name+" · "+x+"%");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});}
    private void switchMode(boolean on){if(busy)return;editingOnline=on;offline.setVisibility(on?View.GONE:View.VISIBLE);online.setVisibility(on?View.VISIBLE:View.GONE);offlineTab.setAlpha(on?.65f:1);onlineTab.setAlpha(on?1:.65f);}
    private void refresh(){pick.setEnabled(!busy);offlineTab.setEnabled(!busy);onlineTab.setEnabled(!busy);boolean has=original!=null;compare.setEnabled(!busy&&previewEdited!=null);reset.setEnabled(!busy&&has);enhance.setEnabled(!busy&&has);generate.setEnabled(!busy&&has);export.setEnabled(!busy&&has&&edited);ratio.setEnabled(!busy);format.setEnabled(!busy);progress.setVisibility(busy?View.VISIBLE:View.GONE);}
    private void working(String s){busy=true;status.setText(s);refresh();}
    private void done(String s){if(isDestroyed())return;busy=false;status.setText(s);refresh();}
    private void display(){preview.setImageBitmap(showOriginal||previewEdited==null?previewOriginal:previewEdited);dimensions.setText((showOriginal?"Original":edited?currentSourceLabel:"Original")+" · "+(edited&&!showOriginal&&generated!=null?"AI result preview":sourceW+" × "+sourceH+" source"));}
    private void pickPhoto(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
    private Bitmap decode(Uri uri,int edge,boolean upsample) throws IOException {return ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(decoder,info,src)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();int[] d=PixelEngine.dimensions(w,h,upsample?edge:Math.min(edge,Math.max(w,h)));decoder.setTargetSize(d[0],d[1]);decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);decoder.setMutableRequired(true);decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));});}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
        if(request==PICK){Uri uri=data.getData();working("Opening photograph…");worker.execute(()->{try{final int[] size=new int[2];Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(d,i,s)->{size[0]=i.getSize().getWidth();size[1]=i.getSize().getHeight();int[] dims=PixelEngine.dimensions(size[0],size[1],Math.min(1280,Math.max(size[0],size[1])));d.setTargetSize(dims[0],dims[1]);d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});runOnUiThread(()->{preview.setImageDrawable(null);releasePreviews();if(generated!=null)generated.delete();generated=null;original=uri;previewOriginal=b;sourceW=size[0];sourceH=size[1];edited=false;showOriginal=false;display();done("Photo ready. Choose an editing mode.");});}catch(Throwable e){error(e);}});}
        else if(request==SAVE)exportTo(data.getData());
    }
    private void releasePreviews(){if(previewOriginal!=null)previewOriginal.recycle();if(previewEdited!=null)previewEdited.recycle();previewOriginal=previewEdited=null;}
    private void resetPhoto(){preview.setImageDrawable(null);if(previewEdited!=null)previewEdited.recycle();previewEdited=null;edited=false;showOriginal=false;if(generated!=null)generated.delete();generated=null;display();done("Original restored.");}
    private float appliedAmount,appliedNoise;private boolean appliedProtect;
    private Bitmap process(Bitmap b,float a,float n,boolean keep){
        int w=b.getWidth(),h=b.getHeight();int[] prev=new int[w],cur=new int[w],next=new int[w],out=new int[w];
        b.getPixels(cur,0,w,0,0,w,1);System.arraycopy(cur,0,prev,0,w);
        for(int y=0;y<h;y++){if(y+1<h)b.getPixels(next,0,w,0,y+1,w,1);else System.arraycopy(cur,0,next,0,w);
            for(int x=0;x<w;x++)out[x]=PixelEngine.pixel(cur[Math.max(0,x-1)],cur[x],cur[Math.min(w-1,x+1)],prev[x],next[x],a,n,keep);
            b.setPixels(out,0,w,0,y,w,1);int[] t=prev;prev=cur;cur=next;next=t;
        }return b;
    }
    private void enhance(){if(original==null||busy)return;float a=amount.getProgress()/100f,n=noise.getProgress()/100f;boolean k=protect.isChecked();Uri u=original;working("Enhancing locally…");worker.execute(()->{try{Bitmap b=process(decode(u,1280,false),a,n,k);runOnUiThread(()->{preview.setImageDrawable(null);if(previewEdited!=null)previewEdited.recycle();if(generated!=null)generated.delete();generated=null;previewEdited=b;appliedAmount=a;appliedNoise=n;appliedProtect=k;currentSourceLabel="Offline enhanced";edited=true;showOriginal=false;display();done("Local enhancement ready. Export at 4K.");});}catch(Throwable e){error(e);}});}
    private void confirmOnline(){if(original==null||busy)return;String p=custom.getText().toString().trim(),url=endpoint.getText().toString().trim(),t=token.getText().toString();if(p.isEmpty()||!url.startsWith("https://")||t.isEmpty()){status.setText("Enter a custom prompt, HTTPS server URL and access token.");return;}
        try{URL parsed=new URL(url);if(!"https".equals(parsed.getProtocol())||parsed.getHost().isEmpty()||parsed.getUserInfo()!=null)throw new Exception();}catch(Exception e){status.setText("Invalid HTTPS server URL.");return;}
        new AlertDialog.Builder(this).setTitle("Send photo to online AI?").setMessage("This sends your selected photo and prompt to "+url+". The server may forward them to an AI provider and charge usage fees. Continue only if you trust this service.").setNegativeButton("Cancel",null).setPositiveButton("Send & edit",(d,w)->onlineEdit(p,url,t)).show();
    }
    private void onlineEdit(String p,String url,String t){getPreferences(MODE_PRIVATE).edit().putString("endpoint",url).apply();working("Online AI editing…");Uri u=original;worker.execute(()->{File tmp=null;HttpURLConnection c=null;Bitmap input=null;try{
        input=decode(u,1536,false);ByteArrayOutputStream jpeg=new ByteArrayOutputStream();if(!input.compress(Bitmap.CompressFormat.JPEG,95,jpeg))throw new IOException("Photo preparation failed");input.recycle();input=null;
        String boundary="Fusion"+System.nanoTime();c=(HttpURLConnection)new URL(url).openConnection();c.setRequestMethod("POST");c.setInstanceFollowRedirects(false);c.setConnectTimeout(20000);c.setReadTimeout(300000);c.setDoOutput(true);c.setChunkedStreamingMode(8192);c.setRequestProperty("Authorization","Bearer "+t);c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
        try(OutputStream o=c.getOutputStream()){o.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"prompt\"\r\n\r\n"+p+"\r\n--"+boundary+"\r\nContent-Disposition: form-data; name=\"image\"; filename=\"photo.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));jpeg.writeTo(o);o.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));}
        int code=c.getResponseCode();if(code!=200)throw new IOException("Server returned HTTP "+code);String type=c.getContentType();if(type==null||!type.startsWith("image/"))throw new IOException("Expected image response");tmp=File.createTempFile("fusion-online-",".img",getCacheDir());try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(tmp)){byte[] buf=new byte[8192];long count=0;int len;while((len=in.read(buf))!=-1){count+=len;if(count>30L*1024*1024)throw new IOException("Response exceeds 30 MB");out.write(buf,0,len);}}
        final File result=tmp;Bitmap b=decode(Uri.fromFile(result),1280,false);runOnUiThread(()->{preview.setImageDrawable(null);if(previewEdited!=null)previewEdited.recycle();if(generated!=null)generated.delete();generated=result;previewEdited=b;edited=true;currentSourceLabel="Online AI result";showOriginal=false;display();done("Online edit ready. Review identity before exporting.");});tmp=null;
    }catch(Throwable e){error(e);}finally{if(c!=null)c.disconnect();if(input!=null)input.recycle();if(tmp!=null)tmp.delete();}});}
    private void savePicker(){if(!edited||busy)return;int f=format.getSelectedItemPosition();String[] mime={"image/jpeg","image/png","image/webp"},ext={"jpg","png","webp"};Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime[f]);i.putExtra(Intent.EXTRA_TITLE,"DSLR-FUSION-4K-"+System.currentTimeMillis()+"."+ext[f]);startActivityForResult(i,SAVE);}
    private void exportTo(Uri target){int f=format.getSelectedItemPosition(),r=ratio.getSelectedItemPosition();double[] ratios={0,.8,1,9d/16,9d/20,16d/9};Uri u=generated!=null?Uri.fromFile(generated):original;boolean local=generated==null;float a=appliedAmount,n=appliedNoise;boolean k=appliedProtect;working("Preparing 4K photo…");worker.execute(()->{Bitmap b=null,out=null;try{b=decode(u,3840,true);if(local)process(b,a,n,k);
        if(r==0)out=b;else{int w=b.getWidth(),h=b.getHeight();double rw=ratios[r];int cw=w,ch=h;if(w/(double)h>rw)cw=Math.max(1,(int)Math.round(h*rw));else ch=Math.max(1,(int)Math.round(w/rw));int[] dims=PixelEngine.dimensions(cw,ch,3840);out=Bitmap.createBitmap(dims[0],dims[1],Bitmap.Config.ARGB_8888);Canvas cv=new Canvas(out);cv.drawColor(Color.WHITE);cv.drawBitmap(b,new Rect((w-cw)/2,(h-ch)/2,(w-cw)/2+cw,(h-ch)/2+ch),new Rect(0,0,dims[0],dims[1]),new Paint(Paint.FILTER_BITMAP_FLAG));b.recycle();b=null;}
        Bitmap.CompressFormat fmt=f==1?Bitmap.CompressFormat.PNG:f==2?Bitmap.CompressFormat.WEBP:Bitmap.CompressFormat.JPEG;
        try(OutputStream o=getContentResolver().openOutputStream(target,"w")){if(o==null||!out.compress(fmt,100,o))throw new IOException("Unable to save file");}
        int w=out.getWidth(),h=out.getHeight();runOnUiThread(()->done("Saved "+w+" × "+h+" · 4K long edge · no watermark"));
    }catch(Throwable e){error(e);}finally{if(out!=null&&!out.isRecycled())out.recycle();if(b!=null&&!b.isRecycled())b.recycle();}});}
    private void error(Throwable e){String msg=e instanceof OutOfMemoryError?"Insufficient memory. Close other apps and retry.":e.getMessage();runOnUiThread(()->done("Error: "+(msg==null?"Unable to process photo":msg)));}
    @Override protected void onDestroy(){super.onDestroy();worker.shutdownNow();if(generated!=null)generated.delete();}
}
