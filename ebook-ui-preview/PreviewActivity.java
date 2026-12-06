package com.hitel.ebookuipreview;

import android.app.Activity;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.content.*;
import android.content.res.*;
import android.content.res.loader.*;
import android.net.Uri;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Resource-only inspection. Never loads original DEX or calls vendor services. */
public final class PreviewActivity extends Activity {
    private final String[] names={"교보문고","교보eBook","FBReader","알라딘","YES24","리디","윌라","밀리의 서재"};
    private final ArrayList<Source> sources=new ArrayList<>();
    private ResourcesLoader loader;
    private Resources sourceRes;
    private Context sourceContext;
    private final ArrayList<ResourcesProvider> providers=new ArrayList<>();
    private Source selected;
    private String activePath="";
    private LinearLayout body;
    private TextView status;
    private int importedIndex;
    private static final int PICK=42;
    private static final long MAX_INPUT=1500L*1024*1024;
    static final class Source {
        String name;
        File[] files;
        final ArrayList<String> layouts=new ArrayList<>();
        final ArrayList<String> errors=new ArrayList<>();
        Source(String n,File[] f){name=n;files=f;}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        // Packaged originals are optional private build inputs, not public repository assets.
        for(int i=0;i<names.length;i++){
            try {
                String[] list=getAssets().list("sources/"+i);
                if(list==null||list.length==0)continue;
                ArrayList<File> files=new ArrayList<>();
                for(String name:list){
                    if(!name.endsWith(".apk"))continue;
                    File f=new File(getFilesDir(),"bundled-"+i+"-"+files.size()+".apk");
                    try(InputStream in=getAssets().open("sources/"+i+"/"+name)){copy(in,f);}
                    files.add(f);
                }
                if(!files.isEmpty()) sources.add(new Source(names[i],files.toArray(new File[0])));
            }catch(Exception e){android.util.Log.e("HITEL_UI","bundle source "+i,e);}
        }
        showHome();
    }
    private void copy(InputStream in,File out)throws IOException {
        try(OutputStream os=new FileOutputStream(out)){
            byte[] b=new byte[65536];int n;long total=0;
            while((n=in.read(b))!=-1){total+=n;if(total>MAX_INPUT)throw new IOException("input size limit");os.write(b,0,n);}
        }
    }
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private void base(String title){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        status=new TextView(this);status.setTextColor(Color.DKGRAY);status.setTextSize(16);status.setPadding(dp(12),dp(12),dp(12),dp(8));status.setText(title);root.addView(status);
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(12),0,dp(12),dp(12));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }
    private void button(String label,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setOnClickListener(v->action.run());body.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }
    private void showHome(){
        releaseSource();selected=null;activePath="";
        base("전자책 UI 비교 · 원본 리소스 미리보기");
        for(int i=0;i<names.length;i++){
            final String name=names[i];Source match=null;for(Source s:sources)if(s.name.equals(name))match=s;
            if(match==null)button(name+" · 원본 파일 미확보 / 가져오기",()->pick(name));
            else {final Source s=match;button(name+" · 레이아웃 탐색",()->open(s));}
        }
        button("추가 원본 APK/XAPK 가져오기",()->pick("추가 원본"));
    }
    private String pendingName="";
    private void pick(String name){
        pendingName=name;Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("*/*");in.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(in,PICK);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||result!=RESULT_OK||data==null)return;
        Uri uri=data.getData();
        try{
            File bundle=new File(getFilesDir(),"import-"+(++importedIndex)+".zip");
            try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("no input");copy(in,bundle);}
            ArrayList<File> files=new ArrayList<>();
            try(ZipFile z=new ZipFile(bundle)){
                if(z.getEntry("AndroidManifest.xml")!=null&&z.getEntry("resources.arsc")!=null)files.add(bundle);
                else {
                    Enumeration<? extends ZipEntry> entries=z.entries();
                    long expanded=0;
                    while(entries.hasMoreElements()){
                        ZipEntry e=entries.nextElement();if(e.isDirectory()||!e.getName().endsWith(".apk"))continue;
                        if(e.getSize()<0||e.getSize()>MAX_INPUT|| (expanded+=e.getSize())>MAX_INPUT)throw new IOException("expanded size limit");
                        File f=new File(getFilesDir(),"part-"+importedIndex+"-"+files.size()+".apk");
                        try(InputStream in=z.getInputStream(e)){copy(in,f);}
                        files.add(f);
                    }
                }
            }
            if(files.isEmpty())throw new IOException("APK not found");
            Source s=new Source(pendingName,files.toArray(new File[0]));sources.removeIf(a->a.name.equals(s.name));sources.add(s);open(s);
        }catch(Exception e){showHome();status.setText("원본 가져오기 실패: "+e.getMessage());}
    }
    private void releaseSource(){
        if(sourceRes!=null&&loader!=null){try{sourceRes.removeLoaders(loader);}catch(Exception ignored){}}
        for(ResourcesProvider p:providers){try{p.close();}catch(Exception ignored){}}
        providers.clear();loader=null;sourceRes=null;sourceContext=null;
    }
    private void open(Source s){
        releaseSource();selected=s;s.layouts.clear();s.errors.clear();
        try{
            loader=new ResourcesLoader();
            for(File f:s.files){
                try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY)){
                    ResourcesProvider p=ResourcesProvider.loadFromApk(fd);providers.add(p);loader.addProvider(p);
                }
            }
            // No app resources in this preview APK; all loaded resource IDs stay in the original namespace.
            Configuration cfg=new Configuration(getResources().getConfiguration());
            sourceRes=new Resources(getAssets(),getResources().getDisplayMetrics(),cfg);
            sourceRes.addLoaders(loader);
            sourceContext=new ContextWrapper(this){
                @Override public Resources getResources(){return sourceRes;}
                @Override public AssetManager getAssets(){return sourceRes.getAssets();}
                @Override public Resources.Theme getTheme(){Resources.Theme theme=sourceRes.newTheme();theme.applyStyle(android.R.style.Theme_Material_Light_NoActionBar,true);return theme;}
            };
            TreeSet<String> paths=new TreeSet<>();
            for(File f:s.files)try(ZipFile z=new ZipFile(f)){
                Enumeration<? extends ZipEntry> en=z.entries();
                while(en.hasMoreElements()){
                    String p=en.nextElement().getName();
                    if(p.startsWith("res/")&&p.endsWith(".xml"))paths.add(p);
                }
            }
            Set<String> other=new HashSet<>(Arrays.asList("selector","shape","vector","animated-vector","animation-list","layer-list","inset","ripple","color","gradient","adaptive-icon","font-family","menu","navigation","resources","pathInterpolator","set","objectAnimator","animator","translate","alpha","rotate","scale","transitionSet","transition","bitmap","clip","level-list","animated-selector","animated-rotate","layoutAnimation","gridLayoutAnimation","interpolator","shortcuts","paths","network-security-config","PreferenceScreen","preferences","backup-rules","data-extraction-rules","accessibility-service"));
            for(String p:paths){
                try(XmlResourceParser xml=sourceRes.getAssets().openXmlResourceParser(p)){
                    int event;do{event=xml.next();}while(event!=XmlPullParser.START_TAG&&event!=XmlPullParser.END_DOCUMENT);
                    if(event==XmlPullParser.START_TAG&&!other.contains(xml.getName()))s.layouts.add(p);
                }catch(Exception ex){s.errors.add(p+": "+ex.getClass().getSimpleName());}
            }
            showList();
        }catch(Exception e){showHome();status.setText("리소스 로드 실패: "+e);android.util.Log.e("HITEL_UI","resource load",e);}
    }
    private void showList(){
        if(selected==null){showHome();return;}
        activePath="";base(selected.name+" · XML 표시 후보 "+selected.layouts.size()+" · 읽기 오류 "+selected.errors.size());
        button("전체 앱 목록",this::showHome);
        for(String p:selected.layouts)button(p,()->render(p));
        android.util.Log.i("HITEL_UI","LAYOUT_SCAN "+selected.name+" "+selected.layouts.size()+" errors="+selected.errors.size());
    }
    private void render(String path){
        activePath=path;base(selected.name+" · "+path);
        button("이전 화면 목록",this::showList);
        FrameLayout host=new FrameLayout(this);body.addView(host,new LinearLayout.LayoutParams(-1,-2));
        // Do not instantiate vendor custom classes or run any original code.
        LayoutInflater inflater=LayoutInflater.from(this).cloneInContext(sourceContext);
        inflater.setFactory2(new LayoutInflater.Factory2(){
            @Override public View onCreateView(String name,Context context,android.util.AttributeSet a){return create(name,context,a);}
            @Override public View onCreateView(View parent,String name,Context context,android.util.AttributeSet a){return create(name,context,a);}
            private View create(String name,Context c,android.util.AttributeSet a){
                String simple=name.substring(name.lastIndexOf('.')+1);
                switch(simple){
                    case "TextView":return new TextView(c,a);
                    case "Button":return new Button(c,a);
                    case "ImageView":return new ImageView(c,a);
                    case "ImageButton":return new ImageButton(c,a);
                    case "EditText":return new EditText(c,a);
                    case "CheckBox":return new CheckBox(c,a);
                    case "RadioButton":return new RadioButton(c,a);
                    case "LinearLayout":return new LinearLayout(c,a);
                    case "RelativeLayout":return new RelativeLayout(c,a);
                    case "FrameLayout":return new FrameLayout(c,a);
                    case "ScrollView":return new ScrollView(c,a);
                    case "HorizontalScrollView":return new HorizontalScrollView(c,a);
                    case "ProgressBar":return new ProgressBar(c,a);
                    case "SeekBar":return new SeekBar(c,a);
                    case "Space":return new Space(c,a);
                    case "View":return new View(c,a);
                    default:
                        // Unsupported view classes are explicitly counted, never claimed original parity.
                        android.util.Log.w("HITEL_UI","SUBSTITUTED_VIEW "+name+" path="+activePath);
                        if(simple.contains("Text")||simple.contains("Button"))return new TextView(c,a);
                        if(simple.contains("Image"))return new ImageView(c,a);
                        return new FrameLayout(c,a);
                }
            }
        });
        try(XmlResourceParser xml=sourceRes.getAssets().openXmlResourceParser(path)){
            inflater.inflate(xml,host,true);
            android.util.Log.i("HITEL_UI","LAYOUT_INFLATED "+path+" children="+host.getChildCount());
        }catch(Exception e){
            host.removeAllViews();TextView t=new TextView(this);t.setText("표시 실패: "+e.getClass().getSimpleName()+" "+e.getMessage());host.addView(t);android.util.Log.e("HITEL_UI","LAYOUT_FAILED "+path,e);
        }
    }
    @Override public void onBackPressed(){if(!activePath.isEmpty())showList();else if(selected!=null)showHome();else super.onBackPressed();}
    @Override protected void onDestroy(){releaseSource();super.onDestroy();}
}
