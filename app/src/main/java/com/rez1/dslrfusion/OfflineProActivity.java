package com.rez1.dslrfusion;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.*;

public final class OfflineProActivity extends Activity {
    private static final int PICK=90,SAVE=91,CYAN=0xff89ecff,WHITE=0xfff3f8ff,GREEN=0xff39ff14,BG=0xff0b1427;
    private static final String[] GROUPS={"Light","Color / HSL","Tone curves","Detail / Portrait","DSLR focus","Effects","Crop / Geometry"};
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable previewJob=this::startPreview;
    private ProSettings recipe=new ProSettings();
    private PhotoAnalysis analysis;private PersonMask personMask;private boolean detecting;
    private final EditHistory history=new EditHistory(recipe);
    private Bitmap originalPreview,resultPreview;
    private Uri source;
    private int sourceW,sourceH,category,curveChannel,hslChannel,revision,renderedRevision=-1;
    private boolean rendering,loading,exporting,picking,savingPicker,showOriginal,closing;
    private ImageView image;
    private TextView status,info;
    private LinearLayout toolList;
    private Button importButton,reviewButton,exportButton,undoButton,redoButton,resetButton,presetButton,beforeButton,quickButton;
    private Dialog viewer;
    private ProSettings exportRecipe;
    private int exportEdge,exportFormat;
    private boolean reopenOnSave;
    private String message="Import a photo to start editing";

    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
    private android.graphics.drawable.Drawable glass(int a,int b,int rim,int radius){return FusionGlass.surface(a,b,rim,dp(radius),dp(1),false);}
    private void add(LinearLayout parent,View v,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);parent.addView(v,p);}
    private Button button(String title,int a,int b,int rim,Runnable action){Button x=new Button(this);x.setAllCaps(false);x.setText(title);x.setTextSize(13);x.setTextColor(WHITE);x.setMinHeight(dp(46));x.setMinimumHeight(dp(46));x.setPadding(dp(8),dp(4),dp(8),dp(4));x.setBackgroundTintList(null);x.setBackground(FusionGlass.surface(a,b,rim,dp(13),dp(1),true));x.setElevation(dp(3));x.setOnClickListener(v->action.run());return x;}
    private Button simple(String label,Runnable action){return button(label,0xff235274,0xff344174,0xff82b9eb,action);}
    private void row(LinearLayout parent,View... children){LinearLayout l=new LinearLayout(this);for(View v:children){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),0,dp(2),0);l.addView(v,p);}add(parent,l,4);}
    private Spinner spinner(String[] list,int selected,java.util.function.IntConsumer action){
        Spinner v=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,list);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);v.setAdapter(a);v.setSelection(selected);
        v.setBackground(glass(0xff253e5e,0xff203147,0xff537b9f,10));v.setPadding(dp(10),dp(6),dp(10),dp(6));
        v.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View view,int p,long id){if(v.isAttachedToWindow())action.accept(p);}public void onNothingSelected(AdapterView<?> parent){}});
        return v;
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);buildLayout();}
    private void buildLayout(){
        boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout root=col();root.setPadding(dp(10),dp(8),dp(10),dp(8));root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff183950,0xff10182f,0xff232043}));
        setContentView(root);
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        Button back=simple("‹ Studios",()->leave());head.addView(back,new LinearLayout.LayoutParams(dp(88),-2));LinearLayout tit=col();tit.setPadding(dp(10),0,dp(4),0);TextView title=text("MANUAL PRO EDITOR",18,WHITE);title.setTypeface(null,Typeface.BOLD);tit.addView(title);tit.addView(text("Offline • on-device processing",11,0xff9fe9cd));head.addView(tit,new LinearLayout.LayoutParams(0,-2,1));add(root,head,0);
        LinearLayout body=new LinearLayout(this);body.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout photo=col();photo.setPadding(dp(8),dp(7),dp(8),dp(5));photo.setBackground(glass(0xff1c5269,0xff26345a,0xff78d0e3,18));
        if(landscape){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.rightMargin=dp(7);body.addView(photo,p);}else body.addView(photo,new LinearLayout.LayoutParams(-1,-2));
        importButton=button("+  Import photo",0xff227d77,0xff34508b,0xff96ffdd,()->pick());add(photo,importButton,0);
        image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackground(glass(0xff111a2e,0xff0a1224,0xff527d9e,10));
        int screenDp=getResources().getConfiguration().screenHeightDp;
        LinearLayout.LayoutParams ip=landscape?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(-1,dp(Math.max(130,Math.min(228,screenDp*.27f))));
        ip.topMargin=dp(5);photo.addView(image,ip);image.setContentDescription("Photo live preview; in DSLR focus tap to choose focus.");
        image.setOnTouchListener((v,event)->{
            if(category==4&&!recipe.personMode&&source!=null&&!locked()&&!showOriginal&&currentResult()&&event.getActionMasked()==MotionEvent.ACTION_UP){
                float[] f=ProGeometry.focus(event.getX(),event.getY(),image.getWidth(),image.getHeight(),resultPreview.getWidth(),resultPreview.getHeight());
                if(f!=null){recipe.v[ProSettings.FOCUS_X]=Math.round(f[0]*100);recipe.v[ProSettings.FOCUS_Y]=Math.round(f[1]*100);history.commit(recipe);renderTools();requestPreview();}
                v.performClick();return true;
            }return category==4&&!recipe.personMode&&source!=null&&!locked()&&!showOriginal;
        });
        info=text("No photo selected",11,0xffbfe8fa);info.setGravity(Gravity.CENTER);add(photo,info,3);
        status=text(message,11,0xffc7f9e7);status.setGravity(Gravity.CENTER);add(photo,status,3);
        beforeButton=simple("Original",()->{showOriginal=!showOriginal;display();});
        undoButton=simple("Undo",()->{if(source!=null&&!locked()){history.commit(recipe);recipe=history.undo();showOriginal=false;renderTools();requestPreview();}});
        redoButton=simple("Redo",()->{if(source!=null&&!locked()){recipe=history.redo();showOriginal=false;renderTools();requestPreview();}});
        row(photo,beforeButton,undoButton,redoButton);

        LinearLayout controls=col();controls.setPadding(dp(7),dp(4),dp(7),dp(4));
        if(landscape)body.addView(controls,new LinearLayout.LayoutParams(0,-1,1));else body.addView(controls,new LinearLayout.LayoutParams(-1,0,1));
        presetButton=button("Presets",0xff59448e,0xff31366d,0xffc6b1ff,()->presets());
        resetButton=button("Reset all",0xff60344e,0xff313453,0xffedaccf,()->{if(!locked()&&source!=null){recipe=new ProSettings();history.commit(recipe);showOriginal=false;renderTools();requestPreview();}});
        quickButton=button("Auto tone",0xff247966,0xff2f597e,0xff7effd4,()->quickTone());
        row(controls,quickButton,presetButton,resetButton);
        add(controls,spinner(GROUPS,category,i->{if(category!=i){category=i;renderTools();}}),6);
        ScrollView editScroll=new ScrollView(this);editScroll.setFillViewport(false);toolList=col();toolList.setPadding(dp(5),dp(3),dp(5),dp(8));editScroll.addView(toolList);controls.addView(editScroll,new LinearLayout.LayoutParams(-1,0,1));
        renderTools();
        reviewButton=button("✦  Review result",0xff8047b0,0xff325e9f,0xffd4b1ff,()->review());
        exportButton=button("↓  Export photo",0xff9a682b,0xff2e6681,0xffffce80,()->chooseExport(false));
        row(root,reviewButton,exportButton);
        TextView credit=text("Developed by Md. Rezwanul Islam",10,GREEN);credit.setGravity(Gravity.END);credit.setTypeface(null,Typeface.BOLD_ITALIC);credit.setShadowLayer(dp(2),0,0,GREEN);add(root,credit,4);
        display();updateButtons();
    }
    private void setStatus(String s){message=s;if(status!=null)status.setText(s);}
    private boolean locked(){return loading||exporting||picking||savingPicker||detecting||closing;}
    private boolean currentResult(){return resultPreview!=null&&renderedRevision==revision;}
    private void updateButtons(){
        if(importButton==null||reviewButton==null)return;
        boolean has=source!=null,ready=has&&!locked()&&currentResult()&&!rendering;
        importButton.setEnabled(!locked()&&!rendering);
        reviewButton.setEnabled(ready);exportButton.setEnabled(ready);
        beforeButton.setEnabled(has&&!locked());undoButton.setEnabled(has&&!locked()&&history.canUndo());redoButton.setEnabled(has&&!locked()&&history.canRedo());
        resetButton.setEnabled(has&&!locked());presetButton.setEnabled(has&&!locked());quickButton.setEnabled(has&&!locked()&&analysis!=null);
        if(toolList!=null)setToolsEnabled(toolList,has&&!locked());
        reviewButton.setAlpha(ready?1:.5f);exportButton.setAlpha(ready?1:.5f);
    }
    private void setToolsEnabled(View view,boolean enabled){view.setEnabled(enabled);if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)setToolsEnabled(group.getChildAt(i),enabled);}}
    private void display(){
        if(image==null)return;Bitmap b=showOriginal||resultPreview==null?originalPreview:resultPreview;
        image.setImageBitmap(b);
        if(beforeButton!=null)beforeButton.setText(showOriginal?"Edited":"Original");
        if(info!=null){if(source==null)info.setText("No photo selected");else if(showOriginal)info.setText("Original · "+sourceW+" × "+sourceH);else{
            ProGeometry.Plan plan=ProGeometry.plan(sourceW,sourceH,recipe,3840);info.setText("Edited · 4K export "+plan.width+" × "+plan.height);
        }}
    }
    private void renderTools(){
        if(toolList==null)return;toolList.removeAllViews();
        switch(category){
            case 0:slider("Exposure",ProSettings.EXP,-100,100);slider("Brightness",ProSettings.BRIGHT,-100,100);slider("Contrast",ProSettings.CONTRAST,-100,100);slider("Highlights",ProSettings.HIGHLIGHT,-100,100);slider("Shadows",ProSettings.SHADOW,-100,100);slider("HDR-style tone",ProSettings.HDR,0,100);slider("Whites",ProSettings.WHITE,-100,100);slider("Blacks",ProSettings.BLACK,-100,100);slider("Dehaze / tonal depth",ProSettings.DEHAZE,-100,100);break;
            case 1:
                slider("Saturation",ProSettings.SAT,-100,100);slider("Vibrance",ProSettings.VIBRANCE,-100,100);slider("Warmth / white balance",ProSettings.TEMP,-100,100);slider("Tint",ProSettings.TINT,-100,100);
                add(toolList,text("HSL color range",13,CYAN),6);
                add(toolList,spinner(new String[]{"All colors","Red","Orange","Yellow","Green","Cyan","Blue","Purple"},hslChannel,i->{if(i!=hslChannel&&!locked()){hslChannel=i;renderTools();}}),2);
                slider("Hue",recipe.hslIndex(hslChannel,0),-100,100);slider("HSL saturation",recipe.hslIndex(hslChannel,1),-100,100);slider("HSL luminance",recipe.hslIndex(hslChannel,2),-100,100);break;
            case 2:
                add(toolList,text("Three-point RGB curves",14,CYAN),2);
                add(toolList,spinner(new String[]{"Master tone","Red","Green","Blue"},curveChannel,i->{if(i!=curveChannel){curveChannel=i;renderTools();}}),4);
                slider("Shadow point (25%)",recipe.curveIndex(curveChannel,0),-48,48);slider("Midtone point (50%)",recipe.curveIndex(curveChannel,1),-48,48);slider("Highlight point (75%)",recipe.curveIndex(curveChannel,2),-48,48);break;
            case 3:
                slider("Noise reduction",ProSettings.DENOISE,0,100);slider("Sharpness",ProSettings.SHARP,0,100);slider("Clarity / texture",ProSettings.CLARITY,0,100);
                CheckBox skin=new CheckBox(this);skin.setText("Gentle skin-tone and texture protection");skin.setTextColor(WHITE);skin.setChecked(recipe.skinProtect);skin.setOnCheckedChangeListener((v,value)->{if(!locked()&&recipe.skinProtect!=value){recipe.skinProtect=value;changed(true);}});add(toolList,skin,5);
                add(toolList,text("No face reshaping. Skin-color protection is a heuristic; enable the people mask in DSLR focus for selective lighting.",11,0xffa9c5dd),2);break;
            case 4:
                row(toolList,button(personMask==null?"Detect people":"People mask",0xff267b72,0xff315484,0xff8affcb,()->detectPeople()),simple("Radial focus",()->{if(!locked()&&recipe.personMode){recipe.personMode=false;history.commit(recipe);renderTools();requestPreview();}}));
                add(toolList,text(recipe.personMode&&personMask!=null?"People mask active • on-device ML":"Radial focus • tap preview to position",12,0xff95ffd7),4);
                slider("Background bokeh",ProSettings.BLUR,0,100);slider("Edge softness",ProSettings.FEATHER,0,100);
                if(recipe.personMode&&personMask!=null){slider("Subject relighting",ProSettings.RELIGHT,-100,100);slider("Background light",ProSettings.BG_EXPOSURE,-100,100);add(toolList,text("Check hair, hands and edges in Compare. Mask may be imperfect.",11,0xffa9c5dd),4);}
                else{slider("Focus radius",ProSettings.FOCUS_SIZE,0,100);slider("Focus horizontal",ProSettings.FOCUS_X,0,100);slider("Focus vertical",ProSettings.FOCUS_Y,0,100);}
                break;
            case 5:slider("Cinematic split tone",ProSettings.CINEMA,0,100);slider("Vignette",ProSettings.VIGNETTE,0,100);slider("Film fade",ProSettings.FADE,0,100);slider("Black & white blend",ProSettings.MONO,0,100);break;
            case 6:
                row(toolList,simple("Rotate −90°",()->{if(!locked()){recipe.rotation=(recipe.rotation+3)%4;changed(true);}}),simple("Rotate +90°",()->{if(!locked()){recipe.rotation=(recipe.rotation+1)%4;changed(true);}}));
                row(toolList,simple("Flip H",()->{if(!locked()){recipe.flipX=!recipe.flipX;changed(true);}}),simple("Flip V",()->{if(!locked()){recipe.flipY=!recipe.flipY;changed(true);}}));
                add(toolList,text("Crop aspect ratio",13,CYAN),6);
                add(toolList,spinner(new String[]{"Original","Square 1:1","Portrait 4:5","Story 9:16","Landscape 16:9","Phone 9:20","Photo 3:2","Portrait 2:3"},recipe.crop,i->{if(i!=recipe.crop&&!locked()){recipe.crop=i;changed(true);}}),2);
                slider("Crop horizontal position",ProSettings.CROP_X,-100,100);slider("Crop vertical position",ProSettings.CROP_Y,-100,100);slider("Perspective horizontal",ProSettings.KEYSTONE_X,-100,100);slider("Perspective vertical",ProSettings.KEYSTONE_Y,-100,100);break;
        }
        setToolsEnabled(toolList,source!=null&&!locked());
    }
    private void slider(String name,int key,int min,int max){
        TextView l=text(label(name,key,recipe.v[key]),12,WHITE);add(toolList,l,4);
        SeekBar b=new SeekBar(this);b.setMax(max-min);b.setProgress(recipe.v[key]-min);b.setContentDescription(name);add(toolList,b,0);
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            boolean dragging;
            public void onProgressChanged(SeekBar bar,int p,boolean user){if(user&&!locked()){recipe.v[key]=p+min;l.setText(label(name,key,p+min));changed(!dragging);}}
            public void onStartTrackingTouch(SeekBar bar){dragging=true;}
            public void onStopTrackingTouch(SeekBar bar){dragging=false;if(!locked()){history.commit(recipe);updateButtons();}}
        });
    }
    private String label(String name,int key,int val){return name+"  ·  "+(key==ProSettings.EXP?String.format(Locale.US,"%+.1f EV",val/50f):String.valueOf(val));}
    private void changed(boolean commit){if(commit)history.commit(recipe);showOriginal=false;requestPreview();}
    private void quickTone(){
        if(source==null||locked()||analysis==null)return;
        recipe=analysis.localRecipe(recipe);if(recipe.personMode&&personMask!=null){recipe.v[ProSettings.RELIGHT]=analysis.backlit()?22:9;recipe.v[ProSettings.BG_EXPOSURE]=-7;}
        history.commit(recipe);showOriginal=false;renderTools();requestPreview();
    }
    private void detectPeople(){
        if(source==null||locked()||originalPreview==null)return;if(rendering){setStatus("Wait for the live preview, then detect people.");return;}
        if(personMask!=null){recipe.personMode=true;history.commit(recipe);renderTools();requestPreview();return;}
        detecting=true;updateButtons();setStatus("Detecting people on this device…");getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final Bitmap input=originalPreview;worker.execute(()->{
            PersonMask mask=null;String problem=null;
            try{mask=PortraitSegmenter.detect(input);if(!mask.hasPerson()){mask=null;problem="No confident person mask. Use radial focus.";}}
            catch(Exception|LinkageError e){problem="Person detection unavailable. Radial focus still works.";}
            catch(OutOfMemoryError e){problem="Not enough memory for person detection. Use radial focus.";}
            final PersonMask ready=mask;final String error=problem;
            runOnUiThread(()->{detecting=false;if(closing||isDestroyed())return;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);if(ready==null){setStatus(error);updateButtons();if(!currentResult())ui.post(previewJob);return;}personMask=ready;recipe.personMode=true;if(recipe.v[ProSettings.BLUR]==0)recipe.v[ProSettings.BLUR]=40;history.commit(recipe);showOriginal=false;renderTools();requestPreview();});
        });
    }
    private void presets(){if(source==null||locked())return;new AlertDialog.Builder(this).setTitle("Photography presets").setItems(ProSettings.PRESETS,(d,i)->{recipe=ProSettings.preset(i,recipe);history.commit(recipe);showOriginal=false;renderTools();requestPreview();}).setNegativeButton("Cancel",null).show();}
    private void pick(){if(locked()||rendering)return;
        picking=true;ui.removeCallbacks(previewJob);updateButtons();Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");
        try{startActivityForResult(i,PICK);}catch(ActivityNotFoundException e){picking=false;setStatus("Photo picker unavailable");updateButtons();}
    }
    private Bitmap decode(Uri u,int edge,int[] size) throws IOException {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(d,i,src)->{
            int w=i.getSize().getWidth(),h=i.getSize().getHeight();if(size!=null){size[0]=w;size[1]=h;}
            int[] dim=PixelEngine.dimensions(w,h,Math.min(edge,Math.max(w,h)));
            d.setTargetSize(dim[0],dim[1]);d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);d.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
        });
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request==PICK){picking=false;
            if(result!=RESULT_OK||data==null||data.getData()==null){updateButtons();if(source!=null&&!currentResult())ui.post(previewJob);return;}
            Uri u=data.getData();loading=true;ui.removeCallbacks(previewJob);setStatus("Opening original photo…");updateButtons();
            worker.execute(()->{try{int[] sz=new int[2];Bitmap b=decode(u,1024,sz);PhotoAnalysis report=AndroidPhotoAnalysis.analyze(b);
                runOnUiThread(()->{if(closing||isDestroyed()){b.recycle();return;}image.setImageDrawable(null);releaseBitmaps();originalPreview=b;analysis=report;personMask=null;source=u;sourceW=sz[0];sourceH=sz[1];recipe=new ProSettings();history.reset(recipe);renderedRevision=-1;showOriginal=false;loading=false;renderTools();display();requestPreview();});
            }catch(Throwable e){runOnUiThread(()->{if(!closing){loading=false;setStatus(failure(e));updateButtons();if(source!=null&&!currentResult())ui.post(previewJob);}});}});
        }else if(request==SAVE){savingPicker=false;
            if(result!=RESULT_OK||data==null||data.getData()==null){updateButtons();if(reopenOnSave){reopenOnSave=false;review();}return;}
            writeExport(data.getData());
        }
    }
    private void requestPreview(){
        revision++;ui.removeCallbacks(previewJob);if(source!=null&&!locked()){setStatus("Updating live preview…");ui.postDelayed(previewJob,110);}display();updateButtons();
    }
    private void startPreview(){
        if(source==null||originalPreview==null||locked()||rendering)return;
        final Bitmap input=originalPreview;final PersonMask mask=personMask;final ProSettings state=recipe.copy();final int v=revision;
        rendering=true;updateButtons();
        worker.execute(()->{
            Bitmap b=null;Throwable error=null;
            try{
                int longEdge=Math.min(1024,Math.max(input.getWidth(),input.getHeight()));
                ProGeometry.Plan p=ProGeometry.plan(input.getWidth(),input.getHeight(),state,longEdge);
                // Avoid upsampling a small cropped preview.
                int edge=Math.max(1,Math.min(longEdge,(int)Math.round(Math.max(p.cropWidth,p.cropHeight))));
                b=ProRenderer.render(input,state,edge,mask);
            }catch(Throwable e){error=e;}
            final Bitmap rendered=b;final Throwable problem=error;
            runOnUiThread(()->{
                rendering=false;
                if(closing||isDestroyed()){if(rendered!=null)rendered.recycle();return;}
                if(v==revision&&input==originalPreview){
                    if(problem==null&&rendered!=null){image.setImageDrawable(null);if(resultPreview!=null)resultPreview.recycle();resultPreview=rendered;renderedRevision=v;display();setStatus((recipe.personMode&&personMask!=null?"People mask active":"Live preview ready")+(analysis!=null?" · "+analysis.summary():""));}
                    else{if(rendered!=null)rendered.recycle();setStatus(failure(problem));}
                }else{if(rendered!=null)rendered.recycle();if(!locked())ui.post(previewJob);}
                updateButtons();
            });
        });
    }
    private void review(){
        if(!currentResult()||rendering||locked()||closing)return;if(viewer!=null&&viewer.isShowing())return;
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);viewer=d;
        LinearLayout screen=col();screen.setBackgroundColor(BG);screen.setPadding(dp(10),dp(9),dp(10),dp(9));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);TextView title=text("Photo Preview",20,WHITE);title.setTypeface(null,Typeface.BOLD);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));header.addView(simple("Back",d::dismiss),new LinearLayout.LayoutParams(dp(80),-2));add(screen,header,0);
        boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout body=new LinearLayout(this);body.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);screen.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        ResultPreviewView pv=new ResultPreviewView(this,originalPreview,resultPreview);body.addView(pv,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout tools=col();if(landscape){ScrollView side=new ScrollView(this);side.addView(tools);body.addView(side,new LinearLayout.LayoutParams(dp(295),-1));}else body.addView(tools,new LinearLayout.LayoutParams(-1,-2));
        SeekBar split=new SeekBar(this);split.setMax(100);split.setProgress(50);split.setVisibility(View.GONE);split.setContentDescription("Before and after split");
        TextView hint=text("Pinch or double tap to zoom the preview",11,0xffabc8e7);hint.setGravity(Gravity.CENTER);
        java.util.function.IntConsumer choose=i->{pv.setMode(i);split.setVisibility(i==ResultPreviewView.COMPARE?View.VISIBLE:View.GONE);hint.setText(i==ResultPreviewView.COMPARE?"Drag split • framing may differ after crop":"Pinch or double tap to zoom the preview");};
        row(tools,simple("Edited",()->choose.accept(ResultPreviewView.AFTER)),simple("Original",()->choose.accept(ResultPreviewView.BEFORE)),simple("Compare",()->choose.accept(ResultPreviewView.COMPARE)));add(tools,split,2);add(tools,hint,2);
        split.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int x,boolean user){if(user)pv.setDivider(x/100f);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        pv.onDividerChanged(f->split.setProgress(Math.round(f*100)));
        ProGeometry.Plan plan=ProGeometry.plan(sourceW,sourceH,recipe,3840);
        add(tools,text("4K output: "+plan.width+" × "+plan.height,12,0xffb6e7ff),5);
        add(tools,button("↓  Download 4K JPG",0xff9a682b,0xff2e6681,0xffffce80,()->beginSave(3840,0,true)),7);
        add(tools,simple("More export options",()->chooseExport(true)),4);
        d.setContentView(screen);d.setOnDismissListener(x->{if(viewer==d)viewer=null;});d.show();Window w=d.getWindow();if(w!=null){w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);w.setStatusBarColor(BG);w.setNavigationBarColor(BG);}
    }
    private void chooseExport(boolean fromReview){
        if(!currentResult()||locked()||rendering)return;
        LinearLayout c=col();c.setPadding(dp(18),dp(8),dp(18),dp(12));final int[] selected={0,0};
        add(c,text("Resolution",13,CYAN),0);add(c,spinner(new String[]{"4K • 3840 px long edge","2K • 2048 px long edge","Source crop size (max 3840)"},0,i->selected[0]=i),5);
        add(c,text("Format",13,CYAN),8);add(c,spinner(new String[]{"JPG • maximum quality","PNG • lossless","WEBP • maximum quality"},0,i->selected[1]=i),5);
        add(c,text("4K upscales when the source has fewer pixels. Original crop and edits are retained.",12,0xffc3d4eb),8);
        new AlertDialog.Builder(this).setTitle("Export settings").setView(c).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{ProGeometry.Plan plan=ProGeometry.plan(sourceW,sourceH,recipe,3840);int edge=selected[0]==0?3840:selected[0]==1?2048:Math.max(1,(int)Math.round(Math.min(3840,Math.max(plan.cropWidth,plan.cropHeight))));beginSave(edge,selected[1],fromReview);}).show();
    }
    private void beginSave(int edge,int format,boolean fromReview){
        if(!currentResult()||locked()||rendering)return;
        exportRecipe=recipe.copy();exportEdge=edge;exportFormat=format;reopenOnSave=fromReview;savingPicker=true;
        if(viewer!=null)viewer.dismiss();updateButtons();
        String[] mime={"image/jpeg","image/png","image/webp"},ext={"jpg","png","webp"};Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime[format]);i.putExtra(Intent.EXTRA_TITLE,"DSLR-FUSION-PRO-"+System.currentTimeMillis()+"."+ext[format]);
        try{startActivityForResult(i,SAVE);}catch(ActivityNotFoundException e){savingPicker=false;setStatus("File picker unavailable");updateButtons();if(reopenOnSave){reopenOnSave=false;review();}}
    }
    private void writeExport(Uri destination){
        final ProSettings s=exportRecipe.copy();final PersonMask mask=personMask;final Uri input=source;final int edge=exportEdge,format=exportFormat;
        exporting=true;getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setStatus("Rendering high-resolution photo on device…");updateButtons();
        worker.execute(()->{Bitmap original=null,out=null;String result;
            try{
                // Bound input memory independently of the requested final pixel dimensions.
                ProGeometry.Plan full=ProGeometry.plan(sourceW,sourceH,s,edge);
                ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
                int heap=am==null?128:am.getMemoryClass();
                int requested=ExportPlan.nearestInputEdge(sourceW,sourceH,full.cropWidth,full.cropHeight,edge);
                int safeEdge=ExportPlan.safeInputEdge(sourceW,sourceH,full.width,full.height,heap,Math.min(6000,requested));
                original=decode(input,safeEdge,null);
                out=ProRenderer.render(original,s,edge,mask);
                original.recycle();original=null;
                Bitmap.CompressFormat f=format==0?Bitmap.CompressFormat.JPEG:format==1?Bitmap.CompressFormat.PNG:Build.VERSION.SDK_INT>=30?Bitmap.CompressFormat.WEBP_LOSSLESS:Bitmap.CompressFormat.WEBP;
                try(OutputStream file=getContentResolver().openOutputStream(destination,"w")){if(file==null||!out.compress(f,100,file))throw new IOException("Export failed");}
                result="Saved "+out.getWidth()+" × "+out.getHeight()+" • no watermark"+(safeEdge<requested||edge>Math.max(full.cropWidth,full.cropHeight)?" • resampled":"");
            }catch(Throwable e){result=failure(e);}
            finally{if(out!=null&&!out.isRecycled())out.recycle();if(original!=null&&!original.isRecycled())original.recycle();}
            final String msg=result;runOnUiThread(()->{if(closing)return;exporting=false;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);setStatus(msg);updateButtons();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();if(reopenOnSave){reopenOnSave=false;review();}});
        });
    }
    private String failure(Throwable e){return e instanceof OutOfMemoryError?"Not enough memory. Close other apps or use 2K.": "Error: "+(e==null||e.getMessage()==null?"Unable to process photo":e.getMessage());}
    private void releaseBitmaps(){if(originalPreview!=null&&!originalPreview.isRecycled())originalPreview.recycle();if(resultPreview!=null&&!resultPreview.isRecycled())resultPreview.recycle();originalPreview=resultPreview=null;}
    private void leave(){if(exporting||loading||rendering||detecting){new AlertDialog.Builder(this).setTitle("Processing photo").setMessage("Wait for the current operation to finish.").setPositiveButton("OK",null).show();}else finish();}
    @Override public void onBackPressed(){if(viewer!=null&&viewer.isShowing())viewer.dismiss();else leave();}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);boolean reopen=viewer!=null&&viewer.isShowing();if(reopen)viewer.dismiss();if(image!=null)image.setImageDrawable(null);buildLayout();if(reopen)review();}
    @Override protected void onDestroy(){closing=true;ui.removeCallbacksAndMessages(null);if(viewer!=null)viewer.dismiss();worker.shutdownNow();if(image!=null)image.setImageDrawable(null);if(!rendering&&!detecting)releaseBitmaps();super.onDestroy();}
}
