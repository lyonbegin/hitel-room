package kr.hitel.education.preview;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.*;
import java.util.*;
public class UiAudit extends Instrumentation {
 public void onCreate(Bundle b){super.onCreate(b);start();}
 View tagged(View v,String tag){if(tag.equals(v.getTag()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View x=tagged(g.getChildAt(i),tag);if(x!=null)return x;}}return null;}
 public void onStart(){Bundle out=new Bundle();int done=0;try{
  Intent i=new Intent(getTargetContext(),MainActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  MainActivity a=(MainActivity)startActivitySync(i);waitForIdleSync();
  File dir=new File(a.getExternalFilesDir(null),"ui-audit");dir.mkdirs();
  try(PrintWriter report=new PrintWriter(new File(dir,"routes.tsv"),"UTF-8")){
   report.println("id\tmodule\tstatus");
   for(String mod:MainActivity.MODULES){
    runOnMainSync(()->{a.render("catalog");View v=tagged(a.body,"route:index_"+mod);if(v==null||!v.performClick())throw new AssertionError("catalog "+mod);});
    waitForIdleSync();
    for(MainActivity.Page p:a.pages.values())if(p.module.equals(mod)){
     runOnMainSync(()->{a.render("index_"+mod);View route=tagged(a.body,"route:"+p.id);if(route==null||!route.performClick()||!a.current.equals(p.id))throw new AssertionError("route "+p.id);
      TextView title=a.body.findViewById(R.id.title);if(title==null||!p.title.contentEquals(title.getText())||a.body.getChildCount()<3)throw new AssertionError("content "+p.id);});
     waitForIdleSync();Thread.sleep(120);
     Bitmap image=getUiAutomation().takeScreenshot();if(image==null||image.getWidth()<100)throw new AssertionError("screenshot "+p.id);
     try(FileOutputStream f=new FileOutputStream(new File(dir,p.id+".png"))){if(!image.compress(Bitmap.CompressFormat.PNG,90,f))throw new AssertionError("png");}image.recycle();
     report.println(p.id+"\t"+mod+"\tPASS");report.flush();done++;
     runOnMainSync(()->a.onBackPressed());waitForIdleSync();if(!a.current.equals("index_"+mod))throw new AssertionError("back "+p.id);
    }
   }
   runOnMainSync(()->{a.render("c_home");for(int n=1;n<MainActivity.START.length;n++)if(tagged(a.body,"route:"+MainActivity.START[n])==null)throw new AssertionError("main home "+MainActivity.START[n]);});
  }
  if(done!=a.pages.size())throw new AssertionError("coverage");
  out.putString("stream","\nUI_AUDIT_PASS "+done+"\n");out.putInt("routes",done);finish(0,out);
 }catch(Throwable e){out.putString("stream","\nUI_AUDIT_FAIL "+done+" "+e+"\n");finish(1,out);}}
}
