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
    private LinearLayout root,offline,online,workspace,serverPanel;
    private ImageView preview;
    private TextView status,dimensions,promptText,amountLabel,noiseLabel,aiHeading,serverStatus,editHint;
    private EditText custom,endpoint,token;
    private Button pick,editAction,resultButton,compare,export,reset,offlineTab,onlineTab,customTab,serverToggle,viewMaster;
    private Spinner ratio,format,quality,renderSize,outputSize;
    private SeekBar amount,noise;
    private CheckBox protect,rememberToken,identityProtect;
    private CredentialStore credentials;
    private ProgressBar progress;
    private Uri original;
    private File generated;
    private Bitmap previewOriginal,previewEdited;
    private int mode=0; // 0: Master AI, 1: Custom AI, 2: Offline
    private boolean busy=false,showOriginal=false,edited=false,previewReturn=false;
    private Dialog resultDialog;
    private String master="",currentSourceLabel="";
    private int sourceW,sourceH,resultW,resultH;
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
        credentials=new CredentialStore(this);
        File[] stale=getCacheDir().listFiles((dir,name)->name.startsWith("fusion-upload-")||name.startsWith("fusion-v6-"));if(stale!=null)for(File f:stale)if(System.currentTimeMillis()-f.lastModified()>86400000L)f.delete();
        try(InputStream in=getAssets().open("master-prompt.txt")){ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] chunk=new byte[1024];int len;while((len=in.read(chunk))!=-1)buf.write(chunk,0,len);master=new String(buf.toByteArray(),StandardCharsets.UTF_8);}catch(Exception e){master="Preserve original identity. Apply conservative cinematic enhancement.";}
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=column();pad(root,12);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff17294e,0xff0a1024,0xff23133b,BG}));
        scroll.addView(root);setContentView(scroll);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);ImageView brand=new ImageView(this);brand.setImageResource(com.rez1.dslrfusion.R.drawable.brand);header.addView(brand,new LinearLayout.LayoutParams(dp(70),dp(70)));
        LinearLayout titles=column();titles.setPadding(dp(12),0,0,0);TextView title=text("DSLR FUSION",24,WHITE);title.setTypeface(null,Typeface.BOLD);titles.addView(title);titles.addView(text("ONE CLICK AI STUDIO  •  V6.1",11,0xffaabfea));header.addView(titles);add(root,header,0);
        onlineTab=button("✦ Master AI",0xff7950be,0xff392565,0xffd4a7ff,()->switchMode(0)); customTab=button("Custom AI",0xff953a78,0xff472b67,0xffffa1d8,()->switchMode(1)); offlineTab=button("Offline",0xff187c65,0xff174b44,0xff64ffc0,()->switchMode(2));row(root,onlineTab,customTab,offlineTab);
        workspace=panel(0xff263a66,0xff182544,0xff78a7ec);
        pick=button("+  Import photo",0xff226ca3,0xff433c91,0xff74edff,()->pickPhoto());add(workspace,pick,0);
        editAction=button("✦  ONE CLICK EDIT",0xffa64edc,0xff385fc2,0xffe0bdff,()->startOneClick());editAction.setTextSize(16);editAction.setTypeface(null,Typeface.BOLD);add(workspace,editAction,8);
        editHint=text("Master Prompt · Cloud AI",12,0xffddceff);editHint.setGravity(Gravity.CENTER);add(workspace,editHint,4);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminate(true);progress.setVisibility(View.GONE);add(workspace,progress,7);
        status=text("Import a photo to begin",12,0xffb9d4ec);add(workspace,status,7);
        preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setAdjustViewBounds(false);preview.setBackground(glass(0xff101b32,0xff0b1225,0xff40567e,12));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(255));ip.topMargin=dp(10);workspace.addView(preview,ip);preview.setContentDescription("Photo preview. Tap to reopen edited result.");preview.setOnClickListener(v->{if(edited&&!busy)showResultPreview();});
        dimensions=text("Select a photograph to begin",12,0xffa8bde3);dimensions.setGravity(Gravity.CENTER);add(workspace,dimensions,6);
        compare=button("Original / edited",0xff394b81,0xff253659,0xff9caeff,()->{showOriginal=!showOriginal;display();});reset=button("Reset edit",0xff803965,0xff482947,0xffffa3d9,()->resetPhoto());row(workspace,compare,reset);
        resultButton=button("Open result preview",0xff306f91,0xff49378f,0xff8bdcff,()->showResultPreview());add(workspace,resultButton,7);
        add(root,workspace,12);
        offline=panel(0xff165d51,0xff1a3447,0xff64ffc0);heading(offline,"Offline basic enhancement");
        TextView intro=text("Local color and noise adjustments, not prompt-based generative AI.",12,WHITE);add(offline,intro,5);
        
        amountLabel=text("Cinematic enhancement · 65%",13,WHITE);add(offline,amountLabel,9);amount=new SeekBar(this);amount.setMax(100);amount.setProgress(65);add(offline,amount,0);listen(amount,amountLabel,"Cinematic enhancement");
        noiseLabel=text("Noise reduction · 45%",13,WHITE);add(offline,noiseLabel,6);noise=new SeekBar(this);noise.setMax(100);noise.setProgress(45);add(offline,noise,0);listen(noise,noiseLabel,"Noise reduction");
        protect=new CheckBox(this);protect.setText("Gentle skin-tone protection");protect.setTextColor(WHITE);protect.setChecked(true);add(offline,protect,2);
        add(root,offline,12);
        online=panel(0xff673278,0xff332454,0xffe4a5ff);
        aiHeading=text("Master AI · Professional portrait",18,CYAN);aiHeading.setTypeface(null,Typeface.BOLD);add(online,aiHeading,0);
        add(online,text("Cloud AI · Internet and service charges may apply",12,0xffe8d7ff),4);
        custom=field("Describe your desired photo edit…",3);custom.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);add(online,custom,8);
        promptText=text(master,12,0xfff0ddff);promptText.setVisibility(View.GONE);viewMaster=button("View preloaded master prompt",0xff60479e,0xff382b67,0xffd7b3ff,()->promptText.setVisibility(promptText.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));add(online,viewMaster,6);add(online,promptText,6);
        identityProtect=new CheckBox(this);identityProtect.setText("Preserve original identity (custom mode)");identityProtect.setTextColor(WHITE);identityProtect.setChecked(true);add(online,identityProtect,3);
        row(online,text("Render quality",12,WHITE),text("Native render size",12,WHITE));
        quality=select("Extra high","High","Maximum");renderSize=select("Maximum detail","Balanced (2K)");row(online,quality,renderSize);
        serverStatus=text("Server not configured",12,0xfff6c17a);add(online,serverStatus,5);
        serverToggle=button("⚙  AI server settings",0xff3e548d,0xff29335c,0xff97c4ff,()->serverPanel.setVisibility(serverPanel.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));add(online,serverToggle,5);
        serverPanel=column();pad(serverPanel,8);
        add(serverPanel,text("Enter your private HTTPS editing endpoint and backend access token. Never enter an OpenAI API key here.",12,WHITE),3);
        endpoint=field("https://your-server.example/edit",1);endpoint.setSingleLine();endpoint.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);endpoint.setText(credentials.endpoint());add(serverPanel,endpoint,6);
        token=field("Backend access token",1);token.setSingleLine();token.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);token.setText(credentials.token());add(serverPanel,token,6);
        rememberToken=new CheckBox(this);rememberToken.setText("Remember token securely on this device");rememberToken.setTextColor(WHITE);rememberToken.setChecked(!token.getText().toString().isEmpty());add(serverPanel,rememberToken,5);
        row(serverPanel,button("Save settings",0xff176759,0xff254b71,0xff7affcb,()->saveSettings()),button("Forget",0xff714477,0xff452a5b,0xffffa9e3,()->{credentials.clear();endpoint.setText("");token.setText("");rememberToken.setChecked(false);updateServerStatus();}));
        add(serverPanel,button("Require confirmation for every AI edit",0xff3e548d,0xff29335c,0xff97c4ff,()->{if(!busy){credentials.revokeOneTap();updateServerStatus();Toast.makeText(this,"Per-edit confirmation restored.",Toast.LENGTH_SHORT).show();}}),6);
        add(online,serverPanel,5);serverPanel.setVisibility(endpoint.getText().length()==0?View.VISIBLE:View.GONE);updateServerStatus();
        add(root,online,12);
        LinearLayout exp=panel(0xff67421e,0xff342a51,0xffffce76);heading(exp,"Download photo");
        add(exp,text("Crop / wallpaper ratio",12,WHITE),4);ratio=select("Original aspect ratio","Social 4:5","Square 1:1","Story 9:16","Phone wallpaper 9:20","Landscape 16:9");add(exp,ratio,4);
        add(exp,text("Output resolution",12,WHITE),9);outputSize=select("4K · 3840 px long edge","Native result resolution");add(exp,outputSize,4);
        add(exp,text("File format",12,WHITE),9);format=select("JPG · 100%","PNG · lossless","WEBP · 100%");add(exp,format,4);
        export=button("↓  Download photo",0xff9b6329,0xff365a93,0xffffd780,()->savePicker());add(exp,export,10);
        add(exp,text("No watermark. Select native resolution to retain AI-generated pixels, or 4K long-edge export (resampling if needed). Other ratios use center crop.",12,0xffedd8b7),7);add(root,exp,12);
        TextView credit=text("Developed by Rez1",12,GREEN);credit.setGravity(Gravity.END);credit.setTypeface(null,Typeface.BOLD_ITALIC);credit.setShadowLayer(dp(5),0,dp(1),GREEN);add(root,credit,12);
        switchMode(0);refresh();
    }
    private void listen(SeekBar bar,TextView label,String name){bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int x,boolean user){label.setText(name+" · "+x+"%");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});}
    private void switchMode(int m){if(busy)return;mode=m;offline.setVisibility(m==2?View.VISIBLE:View.GONE);online.setVisibility(m==2?View.GONE:View.VISIBLE);custom.setVisibility(m==1?View.VISIBLE:View.GONE);identityProtect.setVisibility(m==1?View.VISIBLE:View.GONE);viewMaster.setVisibility(m==0?View.VISIBLE:View.GONE);promptText.setVisibility(View.GONE);aiHeading.setText(m==1?"Custom AI · Your prompt":"Master AI · Professional portrait");editHint.setText(m==2?"Offline enhancement · No internet":m==1?"Custom prompt · Cloud AI":"Master Prompt · Cloud AI");editAction.setText("✦  ONE CLICK EDIT");onlineTab.setAlpha(m==0?1:.65f);customTab.setAlpha(m==1?1:.65f);offlineTab.setAlpha(m==2?1:.65f);}
    private boolean validEndpoint(String value){try{URL u=new URL(value);return "https".equals(u.getProtocol())&&!u.getHost().isEmpty()&&u.getUserInfo()==null&&u.getRef()==null&&u.getQuery()==null&&u.getPath().endsWith("/edit");}catch(Exception e){return false;}}
    private void updateServerStatus(){boolean valid=validEndpoint(endpoint.getText().toString().trim())&&!token.getText().toString().trim().isEmpty();serverStatus.setText(valid?(credentials.oneTapAllowed(endpoint.getText().toString().trim(),token.getText().toString().trim())?"Server ready · One-click consent enabled":"Server settings ready · Confirmation required"):"Configure a private HTTPS backend once.");}
    private void saveSettings(){if(busy)return;String u=endpoint.getText().toString().trim(),t=token.getText().toString().trim();if(!validEndpoint(u)||t.isEmpty()){serverStatus.setText("Enter HTTPS URL ending in /edit and your backend token.");return;}try{credentials.save(u,t,rememberToken.isChecked());updateServerStatus();serverPanel.setVisibility(View.GONE);}catch(Exception e){serverStatus.setText("Cannot securely remember token. Uncheck remember and retry.");}}
    private void refresh(){pick.setEnabled(!busy);offlineTab.setEnabled(!busy);onlineTab.setEnabled(!busy);customTab.setEnabled(!busy);boolean has=original!=null;compare.setEnabled(!busy&&previewEdited!=null);reset.setEnabled(!busy&&has);editAction.setEnabled(!busy&&has);editAction.setAlpha(!busy&&has?1f:.55f);editAction.setText(busy?"Processing…":"✦  ONE CLICK EDIT");resultButton.setVisibility(edited?View.VISIBLE:View.GONE);resultButton.setEnabled(!busy&&edited);export.setEnabled(!busy&&has&&edited);ratio.setEnabled(!busy);format.setEnabled(!busy);outputSize.setEnabled(!busy);quality.setEnabled(!busy);renderSize.setEnabled(!busy);custom.setEnabled(!busy);serverToggle.setEnabled(!busy);endpoint.setEnabled(!busy);token.setEnabled(!busy);rememberToken.setEnabled(!busy);progress.setVisibility(busy?View.VISIBLE:View.GONE);}
    private void working(String s){getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);busy=true;status.setText(s);refresh();}
    private void done(String s){if(isDestroyed())return;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);busy=false;status.setText(s);refresh();if(previewReturn){previewReturn=false;showResultPreview();}}
    private void display(){preview.setImageBitmap(showOriginal||previewEdited==null?previewOriginal:previewEdited);dimensions.setText((showOriginal?"Original":edited?currentSourceLabel:"Original")+" · "+(edited&&!showOriginal&&generated!=null?resultW+" × "+resultH+" native AI output":sourceW+" × "+sourceH+" source"));}
    private void pickPhoto(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
    private Bitmap decode(Uri uri,int edge,boolean upsample) throws IOException {return ImageDecoder.decodeBitmap(("file".equals(uri.getScheme())?ImageDecoder.createSource(new File(uri.getPath())):ImageDecoder.createSource(getContentResolver(),uri)),(decoder,info,src)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();int[] d=PixelEngine.dimensions(w,h,upsample?edge:Math.min(edge,Math.max(w,h)));decoder.setTargetSize(d[0],d[1]);decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);decoder.setMutableRequired(true);decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));});}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null){if(request==SAVE&&previewReturn){previewReturn=false;showResultPreview();}return;}
        if(request==PICK){Uri uri=data.getData();working("Opening photograph…");worker.execute(()->{try{final int[] size=new int[2];Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(d,i,s)->{size[0]=i.getSize().getWidth();size[1]=i.getSize().getHeight();int[] dims=PixelEngine.dimensions(size[0],size[1],Math.min(1280,Math.max(size[0],size[1])));d.setTargetSize(dims[0],dims[1]);d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});runOnUiThread(()->{if(isDestroyed()){b.recycle();return;}preview.setImageDrawable(null);releasePreviews();if(generated!=null)generated.delete();generated=null;original=uri;previewOriginal=b;sourceW=size[0];sourceH=size[1];edited=false;showOriginal=false;display();done("Photo ready. Tap One Click Edit.");});}catch(Throwable e){error(e);}});}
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
    private void enhance(){if(original==null||busy)return;float a=amount.getProgress()/100f,n=noise.getProgress()/100f;boolean k=protect.isChecked();Uri u=original;working("Enhancing locally…");worker.execute(()->{try{Bitmap b=process(decode(u,1280,false),a,n,k);runOnUiThread(()->{if(isDestroyed()){b.recycle();return;}preview.setImageDrawable(null);if(previewEdited!=null)previewEdited.recycle();if(generated!=null)generated.delete();generated=null;previewEdited=b;appliedAmount=a;appliedNoise=n;appliedProtect=k;currentSourceLabel="Offline enhanced";edited=true;showOriginal=false;display();done("Local enhancement ready. Review your result.");showResultPreview();});}catch(Throwable e){error(e);}});}
    private void startOneClick(){if(original==null||busy)return;if(mode==2)enhance();else confirmOnline();}
    private void confirmOnline(){
        if(original==null||busy)return;
        final String p=mode==0?master:custom.getText().toString().trim();
        if(p.isEmpty()){status.setText("Enter a custom prompt first.");custom.requestFocus();custom.requestRectangleOnScreen(new Rect(0,0,custom.getWidth(),custom.getHeight()),false);return;}
        String url=endpoint.getText().toString().trim(),t=token.getText().toString().trim();
        if(!validEndpoint(url)||t.isEmpty()){serverPanel.setVisibility(View.VISIBLE);status.setText("Set up your AI server first.");endpoint.requestFocus();endpoint.post(()->endpoint.requestRectangleOnScreen(new Rect(0,0,endpoint.getWidth(),endpoint.getHeight()),false));return;}
        if(Math.max(sourceW,sourceH)>3L*Math.min(sourceW,sourceH)){status.setText("AI render supports ratios from 1:3 to 3:1. Crop the source first.");return;}
        final String finalPrompt=mode==0?p+"\n\nKeep the scene, pose, every person's identity and expression natural. Remove visible digital noise and film grain where appropriate without plastic skin; preserve real detail. Apply authentic professional DSLR lighting and depth of field only when appropriate. Do not add text, logos, or watermarks.":p+(identityProtect.isChecked()?"\nPreserve each person's facial identity, proportions, and expressions unless the requested edit explicitly requires a change.":"");
        final String q=new String[]{"xhigh","high","max"}[quality.getSelectedItemPosition()];
        final String detail=renderSize.getSelectedItemPosition()==0?"maximum":"balanced";
        final String editMode=mode==0?"master":"custom";
        if(credentials.oneTapAllowed(url,t)){onlineEdit(finalPrompt,url,t,q,detail,editMode);return;}
        LinearLayout consent=column();pad(consent,20);
        TextView explanation=text("Your selected photo and prompt will be sent to "+url+" and its AI provider. Each edit may incur API charges. AI can change facial details; review before saving.",14,WHITE);add(consent,explanation,0);
        CheckBox remember=new CheckBox(this);remember.setText("Allow future one-click cloud edits for this server and token (each tap may send a photo and incur charges)");remember.setTextColor(WHITE);add(consent,remember,10);
        new AlertDialog.Builder(this).setTitle("Allow cloud photo editing?").setView(consent)
            .setNegativeButton("Cancel",null).setPositiveButton("Edit photo",(d,w)->{if(remember.isChecked()){credentials.grantOneTap(url,t);updateServerStatus();}onlineEdit(finalPrompt,url,t,q,detail,editMode);}).show();
    }
    private String fieldPart(String boundary,String name,String value){return "--"+boundary+"\r\nContent-Disposition: form-data; name=\""+name+"\"\r\n\r\n"+value+"\r\n";}
    private void onlineEdit(String p,String url,String t,String q,String detail,String editMode){
        working("Preparing original photo for AI…");Uri u=original;
        worker.execute(()->{File tmp=null,upload=null;HttpURLConnection c=null;Bitmap input=null;try{
            input=decode(u,3840,false);upload=File.createTempFile("fusion-upload-",".jpg",getCacheDir());
            try(OutputStream jpeg=new FileOutputStream(upload)){if(!input.compress(Bitmap.CompressFormat.JPEG,98,jpeg))throw new IOException("Photo preparation failed");}
            input.recycle();input=null;if(upload.length()>18L*1024*1024)throw new IOException("Photo exceeds upload limit; use a smaller source.");
            String boundary="Fusion"+java.util.UUID.randomUUID().toString().replace("-","");
            byte[] prefix=(fieldPart(boundary,"prompt",p)+fieldPart(boundary,"quality",q)+fieldPart(boundary,"detail",detail)+fieldPart(boundary,"mode",editMode)+"--"+boundary+"\r\nContent-Disposition: form-data; name=\"image\"; filename=\"photo.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8);
            byte[] suffix=("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8);
            c=(HttpURLConnection)new URL(url).openConnection();c.setRequestMethod("POST");c.setInstanceFollowRedirects(false);c.setConnectTimeout(25000);c.setReadTimeout(600000);c.setDoOutput(true);c.setFixedLengthStreamingMode((long)prefix.length+upload.length()+suffix.length);c.setRequestProperty("Authorization","Bearer "+t);c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
            phase("Uploading original photo…");
            try(OutputStream o=c.getOutputStream();InputStream photo=new FileInputStream(upload)){o.write(prefix);byte[] buf=new byte[16384];int len;while((len=photo.read(buf))!=-1)o.write(buf,0,len);o.write(suffix);}
            upload.delete();upload=null;
            phase("AI is editing your photo… keep the app open.");
            int code=c.getResponseCode();
            if(code!=200){String error="Server HTTP "+code;try(InputStream e=c.getErrorStream()){if(e!=null){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] chunk=new byte[512];int len;while(b.size()<1500&&(len=e.read(chunk))!=-1)b.write(chunk,0,len);org.json.JSONObject json=new org.json.JSONObject(new String(b.toByteArray(),StandardCharsets.UTF_8));error=json.optString("error",error);}}catch(Exception ignored){}throw new IOException(error);}
            String type=c.getContentType();if(type==null||!type.startsWith("image/png"))throw new IOException("Expected PNG result from V6 AI server.");
            phase("Receiving edited photo…");
            tmp=File.createTempFile("fusion-v6-",".png",getCacheDir());
            try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(tmp)){byte[] buf=new byte[16384];long count=0;int len;while((len=in.read(buf))!=-1){count+=len;if(count>40L*1024*1024)throw new IOException("Response exceeds 40 MB");out.write(buf,0,len);}}
            final File result=tmp;BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeFile(result.getAbsolutePath(),bounds);
            if(bounds.outWidth<1||bounds.outHeight<1||bounds.outWidth>3840||bounds.outHeight>3840)throw new IOException("Invalid AI output dimensions");
            phase("Preparing your result preview…");
            final int rw=bounds.outWidth,rh=bounds.outHeight;Bitmap b=decode(Uri.fromFile(result),1280,false);
            runOnUiThread(()->{if(isDestroyed()){b.recycle();result.delete();return;}preview.setImageDrawable(null);if(previewEdited!=null)previewEdited.recycle();if(generated!=null)generated.delete();generated=result;previewEdited=b;resultW=rw;resultH=rh;edited=true;currentSourceLabel="Generative AI result";showOriginal=false;display();done("AI photo ready · "+rw+" × "+rh+". Compare identity before downloading.");showResultPreview();});tmp=null;
        }catch(Throwable e){error(e);}finally{if(c!=null)c.disconnect();if(input!=null)input.recycle();if(tmp!=null)tmp.delete();if(upload!=null)upload.delete();}});
    }
    private void phase(String message){runOnUiThread(()->{if(!isDestroyed()&&busy)status.setText(message);});}
    private void showResultPreview(){
        if(busy||!edited||previewOriginal==null||previewEdited==null||isFinishing()||isDestroyed())return;
        if(resultDialog!=null&&resultDialog.isShowing())return;
        Dialog dialog=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
        resultDialog=dialog;
        LinearLayout screen=column();screen.setBackgroundColor(BG);pad(screen,12);
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=text("Photo Preview",22,WHITE);title.setTypeface(null,Typeface.BOLD);
        head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button close=button("Back",0xff334466,0xff202e4e,0xff97b6e8,dialog::dismiss);
        head.addView(close,new LinearLayout.LayoutParams(dp(82),-2));add(screen,head,0);
        String resolution=generated!=null?"AI output · "+resultW+" × "+resultH:"Offline enhancement · original "+sourceW+" × "+sourceH;
        TextView meta=text(resolution,12,0xffb2c5e9);add(screen,meta,2);
        boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout body=new LinearLayout(this);body.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        screen.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        ResultPreviewView image=new ResultPreviewView(this,previewOriginal,previewEdited);
        if(landscape){LinearLayout.LayoutParams photoParams=new LinearLayout.LayoutParams(0,-1,1);photoParams.rightMargin=dp(10);body.addView(image,photoParams);}
        else{LinearLayout.LayoutParams photoParams=new LinearLayout.LayoutParams(-1,0,1);photoParams.topMargin=dp(9);body.addView(image,photoParams);}
        LinearLayout controls=column();controls.setPadding(0,dp(5),0,0);
        if(landscape){ScrollView options=new ScrollView(this);options.setFillViewport(false);options.addView(controls);body.addView(options,new LinearLayout.LayoutParams(dp(310),-1));}
        else body.addView(controls,new LinearLayout.LayoutParams(-1,-2));
        TextView hint=text("Pinch or double tap to zoom",12,0xffb7c8e8);hint.setGravity(Gravity.CENTER);
        SeekBar slider=new SeekBar(this);slider.setMax(100);slider.setProgress(50);slider.setContentDescription("Before and after split");slider.setVisibility(View.GONE);
        final Button[] choices=new Button[3];
        java.util.function.IntConsumer selectMode=m->{
            image.setMode(m);slider.setVisibility(m==ResultPreviewView.COMPARE?View.VISIBLE:View.GONE);
            hint.setText(m==ResultPreviewView.COMPARE?"Drag the split · Before left, after right":"Pinch or double tap to zoom");
            for(int i=0;i<choices.length;i++)choices[i].setAlpha(i==m?1f:.58f);
        };
        choices[0]=button("Edited",0xff8154bc,0xff3f428f,0xffdcc1ff,()->selectMode.accept(ResultPreviewView.AFTER));
        choices[1]=button("Original",0xff266b8c,0xff2b426d,0xff99e8ff,()->selectMode.accept(ResultPreviewView.BEFORE));
        choices[2]=button("Compare",0xff1e7966,0xff265269,0xff9bffda,()->selectMode.accept(ResultPreviewView.COMPARE));
        row(controls,choices);
        add(controls,slider,3);add(controls,hint,3);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int x,boolean user){if(user)image.setDivider(x/100f);}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}});
        image.onDividerChanged(f->slider.setProgress(Math.round(100*f)));
        selectMode.accept(ResultPreviewView.AFTER);
        Button save4k=button("↓  Download 4K",0xffa06b2e,0xff3b659e,0xffffd782,()->saveFromPreview(false));save4k.setTypeface(null,Typeface.BOLD);add(controls,save4k,10);
        if(generated!=null)add(controls,button("Save native AI PNG",0xff24675c,0xff244b68,0xff9af1dd,()->saveFromPreview(true)),6);
        add(controls,text(generated!=null?"4K: original ratio, JPG. Native PNG retains AI pixels. More formats & crops in the editor.":"4K: original ratio, JPG. More formats & crops in the editor.",11,0xffaabbd7),5);
        TextView feedback=text(status.getText().toString(),12,0xffa9efd0);add(controls,feedback,4);
        dialog.setContentView(screen);dialog.setOnDismissListener(x->{if(resultDialog==dialog)resultDialog=null;});
        dialog.show();Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);w.setStatusBarColor(BG);w.setNavigationBarColor(BG);}
    }
    private void saveFromPreview(boolean nativePng){
        if(busy||!edited)return;
        ratio.setSelection(0);outputSize.setSelection(nativePng?1:0);format.setSelection(nativePng?1:0);
        previewReturn=true;
        if(resultDialog!=null)resultDialog.dismiss();
        savePicker();
    }
    private void savePicker(){if(!edited||busy)return;int f=format.getSelectedItemPosition();String[] mime={"image/jpeg","image/png","image/webp"},ext={"jpg","png","webp"};Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime[f]);i.putExtra(Intent.EXTRA_TITLE,"DSLR-FUSION-"+System.currentTimeMillis()+"."+ext[f]);try{startActivityForResult(i,SAVE);}catch(ActivityNotFoundException e){status.setText("No system file picker is available.");if(previewReturn){previewReturn=false;showResultPreview();}}}
    private void exportTo(Uri target){int f=format.getSelectedItemPosition(),r=ratio.getSelectedItemPosition();boolean nativeResolution=outputSize.getSelectedItemPosition()==1;int desiredEdge=nativeResolution?(generated!=null?Math.max(resultW,resultH):Math.min(3840,Math.max(sourceW,sourceH))):3840;double[] ratios={0,.8,1,9d/16,9d/20,16d/9};Uri u=generated!=null?Uri.fromFile(generated):original;boolean local=generated==null;float a=appliedAmount,n=appliedNoise;boolean k=appliedProtect;working("Preparing high-resolution photo…");worker.execute(()->{Bitmap b=null,out=null;try{if(!local&&nativeResolution&&r==0&&f==1){try(InputStream in=new FileInputStream(new File(u.getPath()));OutputStream o=getContentResolver().openOutputStream(target,"w")){if(o==null)throw new IOException("Cannot open destination");byte[] buf=new byte[16384];int count;while((count=in.read(buf))!=-1)o.write(buf,0,count);}runOnUiThread(()->done("Saved original AI PNG · "+resultW+" × "+resultH));return;}b=decode(u,desiredEdge,true);if(local)process(b,a,n,k);
        if(r==0)out=b;else{int w=b.getWidth(),h=b.getHeight();double rw=ratios[r];int cw=w,ch=h;if(w/(double)h>rw)cw=Math.max(1,(int)Math.round(h*rw));else ch=Math.max(1,(int)Math.round(w/rw));int[] dims=PixelEngine.dimensions(cw,ch,nativeResolution?Math.max(cw,ch):3840);out=Bitmap.createBitmap(dims[0],dims[1],Bitmap.Config.ARGB_8888);Canvas cv=new Canvas(out);cv.drawColor(Color.WHITE);cv.drawBitmap(b,new Rect((w-cw)/2,(h-ch)/2,(w-cw)/2+cw,(h-ch)/2+ch),new Rect(0,0,dims[0],dims[1]),new Paint(Paint.FILTER_BITMAP_FLAG));b.recycle();b=null;}
        Bitmap.CompressFormat fmt=f==1?Bitmap.CompressFormat.PNG:f==2?Bitmap.CompressFormat.WEBP:Bitmap.CompressFormat.JPEG;
        try(OutputStream o=getContentResolver().openOutputStream(target,"w")){if(o==null||!out.compress(fmt,100,o))throw new IOException("Unable to save file");}
        int w=out.getWidth(),h=out.getHeight();runOnUiThread(()->done("Saved "+w+" × "+h+" · no watermark"));
    }catch(Throwable e){error(e);}finally{if(out!=null&&!out.isRecycled())out.recycle();if(b!=null&&!b.isRecycled())b.recycle();}});}
    private void error(Throwable e){String msg=e instanceof OutOfMemoryError?"Insufficient memory. Close other apps and retry.":e.getMessage();runOnUiThread(()->done("Error: "+(msg==null?"Unable to process photo":msg)));}
    @Override public void onBackPressed(){if(busy){new AlertDialog.Builder(this).setTitle("Processing in progress").setMessage("Keep the app open to receive your result. Leaving may discard it and does not necessarily cancel a paid AI operation.").setNegativeButton("Stay",null).setPositiveButton("Leave",(d,w)->finish()).show();}else super.onBackPressed();}
    @Override public void onConfigurationChanged(android.content.res.Configuration configuration){super.onConfigurationChanged(configuration);if(resultDialog!=null&&resultDialog.isShowing()){resultDialog.dismiss();showResultPreview();}}
    @Override protected void onDestroy(){if(resultDialog!=null)resultDialog.dismiss();worker.shutdownNow();if(generated!=null)generated.delete();if(preview!=null)preview.setImageDrawable(null);releasePreviews();super.onDestroy();}
}
