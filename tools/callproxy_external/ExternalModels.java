package com.hitel.callproxy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.util.Log;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ExternalModels {
    private static final int PICK = 19473;
    private static final String TAG = "HITEL_MODEL_IMPORT";
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private static final String MARKER = ".hitel-models-v1";
    private static final class Spec {
        final String name, sha; final long bytes;
        Spec(String n,long b,String h){name=n;bytes=b;sha=h;}
    }
    private static final Spec[] SPECS = {
        new Spec("asr_c1/encoder-epoch-99-avg-1.int8.onnx",42980793L,"db6f51551762e40e549166fe041ea3e45464370b595e9ad23f06478ec3794fbb"),
        new Spec("asr_c1/decoder-epoch-99-avg-1.onnx",13877276L,"89be509a83175261695bdef5fd1c7b9ab1129a663d1284e7ba9f8507b21e0906"),
        new Spec("asr_c1/joiner-epoch-99-avg-1.int8.onnx",3228485L,"bdda356d6f9b8c2d7cee9ee0e26075fa537490f7fd06520be408d287073667b9"),
        new Spec("asr_c1/tokens.txt",56317L,"a8e0e4ec53810e433789b54a5c0134a7eaa2ffca595a6334d54c00da858841d3"),
        new Spec("observer_v2f/Observer_V1_Qwen3.5-0.8B_sparse_v2f_s2_armB_imx_rented_Q4_K_M.gguf",529297024L,"b403184f47fca8016ff110ddc49a74a38a390cf630107db0d807bce2e7943142")
    };
    private static File dir(Context c){return new File(c.getFilesDir(),"models");}
    public static boolean ready(Context c){
        File d=dir(c);
        if(!new File(d,MARKER).isFile()) return false;
        for(Spec s:SPECS){File f=new File(d,s.name);if(!f.isFile()||f.length()!=s.bytes)return false;}
        return true;
    }
    public static void attach(Activity a){
        View demo=a.findViewById(0x7f080041);
        if(demo==null){Log.e(TAG,"HOME_ANCHOR_MISSING");return;}
        Button b=new Button(a);b.setAllCaps(false);
        b.setText(ready(a)?"AI 모델 설치 완료":"AI 모델 ZIP 선택");
        b.setContentDescription(b.getText());
        b.setEnabled(!ready(a));
        b.setOnClickListener(v->{
            if(BUSY.get()||ready(a))return;
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/x-zip-compressed","application/octet-stream"});
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try{a.startActivityForResult(i,PICK);}catch(Exception e){Toast.makeText(a,"파일 탐색기를 열 수 없습니다.",Toast.LENGTH_LONG).show();}
        });
        View child=demo;android.view.ViewParent parent=demo.getParent();
        while(parent instanceof ViewGroup){
            if(parent instanceof LinearLayout && ((LinearLayout)parent).getOrientation()==LinearLayout.VERTICAL){
                LinearLayout group=(LinearLayout)parent;
                group.addView(b,group.indexOfChild(child)+1,new LinearLayout.LayoutParams(-1,-2));
                Log.i(TAG,"HOME_BUTTON_ATTACHED");
                return;
            }
            child=(View)parent;parent=child.getParent();
        }
        View home=a.findViewById(0x7f08011a);
        if(home instanceof FrameLayout){
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);
            ((FrameLayout)home).addView(b,lp);
            Log.i(TAG,"HOME_BUTTON_ATTACHED_FALLBACK");
        }else{
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
            a.addContentView(b,lp);
            Log.i(TAG,"HOME_BUTTON_ATTACHED_OVERLAY");
        }
    }
    public static boolean onResult(Activity a,int request,int result,Intent data){
        if(request!=PICK)return false;
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null)return true;
        if(ready(a)||!BUSY.compareAndSet(false,true))return true;
        Uri uri=data.getData();
        AlertDialog progress=new AlertDialog.Builder(a).setTitle("AI 모델 설치").setMessage("모델 파일을 복사하고 무결성을 확인하는 중입니다.").setCancelable(false).create();
        progress.show();
        new Thread(()->{
            String error=null;
            try{install(a,uri);}catch(Throwable e){error=e.getMessage();if(error==null)error=e.getClass().getSimpleName();Log.e(TAG,"IMPORT_FAILED",e);}
            final String msg=error;
            a.runOnUiThread(()->{
                BUSY.set(false);
                if(!a.isFinishing()&&!a.isDestroyed()){
                    progress.dismiss();
                    if(msg==null){
                        new AlertDialog.Builder(a).setTitle("AI 모델 설치 완료").setMessage("모델이 앱 내부에 저장되었습니다. 앞으로 앱을 업데이트해도 다시 선택할 필요가 없습니다.").setPositiveButton("확인",(d,w)->a.recreate()).setCancelable(false).show();
                    }else new AlertDialog.Builder(a).setTitle("모델 설치 실패").setMessage(msg).setPositiveButton("확인",null).show();
                }
            });
        },"hitel-model-import").start();
        return true;
    }
    private static void deleteTree(File f)throws IOException{
        if(f.isDirectory()){File[] children=f.listFiles();if(children!=null)for(File child:children)deleteTree(child);}
        if(f.exists()&&!f.delete())throw new IOException("임시 파일 삭제 실패");
    }
    private static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
    private static void install(Context c,Uri uri)throws Exception{
        File dest=dir(c), temp=new File(c.getFilesDir(),"models.importing");
        if(temp.exists())deleteTree(temp);
        if(!temp.mkdirs())throw new IOException("임시 저장 폴더 생성 실패");
        long total=0;Map<String,Spec> allowed=new HashMap<>();for(Spec s:SPECS){allowed.put(s.name,s);total+=s.bytes;}
        if(temp.getUsableSpace()<total+32L*1024*1024)throw new IOException("저장 공간이 부족합니다. 약 650MB 이상 확보해 주세요.");
        Set<String> seen=new HashSet<>();byte[] buf=new byte[1024*1024];
        try{
            try(InputStream raw=c.getContentResolver().openInputStream(uri)){
                if(raw==null)throw new IOException("선택한 파일을 열 수 없습니다.");
                try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(raw))){
                    ZipEntry e;
                    while((e=z.getNextEntry())!=null){
                        if(e.isDirectory()){z.closeEntry();continue;}
                        String n=e.getName();if(n.startsWith("models/"))n=n.substring(7);
                        Spec s=allowed.get(n);
                        if(s==null||!seen.add(n))throw new IOException("지원하지 않는 모델 ZIP 항목: "+n);
                        File f=new File(temp,s.name);File p=f.getParentFile();
                        if(!p.isDirectory()&&!p.mkdirs())throw new IOException("모델 폴더 생성 실패");
                        MessageDigest digest=MessageDigest.getInstance("SHA-256");long bytes=0;
                        try(FileOutputStream out=new FileOutputStream(f)){
                            int k;while((k=z.read(buf))!=-1){bytes+=k;if(bytes>s.bytes)throw new IOException("모델 크기 불일치: "+n);digest.update(buf,0,k);out.write(buf,0,k);}
                            out.getFD().sync();
                        }
                        if(bytes!=s.bytes||!hex(digest.digest()).equals(s.sha))throw new IOException("모델 SHA-256 검증 실패: "+n);
                        Log.i(TAG,"MODEL_FILE_VERIFIED "+s.name+" "+bytes);z.closeEntry();
                    }
                }
            }
            if(seen.size()!=SPECS.length)throw new IOException("필수 모델 파일이 누락되었습니다.");
            if(!dest.isDirectory()&&!dest.mkdirs())throw new IOException("모델 저장 폴더 생성 실패");
            File marker=new File(dest,MARKER);if(marker.exists()&&!marker.delete())throw new IOException("기존 상태 파일 삭제 실패");
            for(Spec s:SPECS){
                File src=new File(temp,s.name),dst=new File(dest,s.name),p=dst.getParentFile();
                if(!p.isDirectory()&&!p.mkdirs())throw new IOException("모델 설치 폴더 생성 실패");
                if(dst.exists()&&!dst.delete())throw new IOException("기존 모델 교체 실패");
                if(!src.renameTo(dst))throw new IOException("모델 파일 설치 실패");
            }
            try(FileOutputStream out=new FileOutputStream(marker)){out.write("v1".getBytes("UTF-8"));out.getFD().sync();}
            if(!ready(c))throw new IOException("설치 후 파일 확인 실패");
            Log.i(TAG,"MODEL_IMPORT_SUCCESS "+total);
        }finally{try{deleteTree(temp);}catch(IOException e){Log.w(TAG,"TEMP_CLEANUP",e);}}
    }
}
