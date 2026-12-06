package kr.hitel.education.preview;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
 static final int INK=0xff172924, MUTED=0xff63746B, GREEN=0xff14665D, WHITE=0xffffffff, PALE=0xffE0EEE8, BG=0xffF4F6F4;
 static final String[] MODULES={"class","pulda","qanda","math","vocab","speak","gauth","notes"};
 static final String[] NAMES={"교실","교과 학습","문제 해결","수학 탐구","영어 단어·문법","영어 말하기","AI 과외","자료 기반 학습"};
 static final String[] START={"c_home","p_home","q_home","m_home","v_home","e_home","g_home","n_home"};
 static final String[] DESCS={"학급 공지 · 과제 · 자료","내신 · 기출 · 오답","촬영 · 풀이 · 질문","그래프 · 3D · CAS · 풀이","단어 · 문법 · 복습","회화 · 발음 · 역할극","판서 · 음성 · 과외","자료 · 근거 · 카드"};
 static class Page {String module,id,title,sub,kind; String[] rows; Page(String[] x){module=x[0];id=x[1];title=x[2];sub=x[3];kind=x[4];rows=x[5].split(";");}}
 final LinkedHashMap<String,Page> pages=new LinkedHashMap<>();
 final ArrayDeque<String> history=new ArrayDeque<>();
 String current="c_home"; LinearLayout top,body,nav; ScrollView scroll;
 @Override public void onCreate(Bundle b){super.onCreate(b);read();setContentView(R.layout.shell);top=findViewById(R.id.top);body=findViewById(R.id.body);nav=findViewById(R.id.nav);scroll=findViewById(R.id.scroll);render("c_home");}
 void read(){try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("screens.tsv"),"UTF-8"))){for(String l;(l=r.readLine())!=null;){if(l.startsWith("#")||l.trim().isEmpty())continue;String[] x=l.split("\\|",6);if(x.length!=6||pages.containsKey(x[1]))throw new IllegalStateException(l);pages.put(x[1],new Page(x));}}catch(IOException e){throw new RuntimeException(e);}}
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
 LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
 void add(LinearLayout into,View v,int margin){LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=dp(margin);into.addView(v,p);}
 int moduleIndex(String m){for(int i=0;i<MODULES.length;i++)if(MODULES[i].equals(m))return i;return 0;}
 void go(String id){if(!id.equals(current)){history.push(current);render(id);}}
 @Override public void onBackPressed(){if(!history.isEmpty())render(history.pop());else if(!current.equals("c_home"))render("c_home");else super.onBackPressed();}
 TextView action(String label,Runnable r,boolean solid){TextView v=text(label,14,solid?WHITE:GREEN,true);v.setGravity(Gravity.CENTER);v.setPadding(dp(13),dp(12),dp(13),dp(12));v.setBackground(bg(solid?GREEN:PALE,12));v.setOnClickListener(x->r.run());return v;}
 void btn(LinearLayout parent,String label,String target,boolean solid){TextView a=action(label,()->go(target),solid);a.setTag("route:"+target);add(parent,a,9);}
 String[] parts(String row){return row.split("~",2);}
 void card(LinearLayout parent,String title,String detail,String route){LinearLayout c=(LinearLayout)getLayoutInflater().inflate(R.layout.item_card,parent,false);c.setBackground(bg(WHITE,15));((TextView)c.findViewById(R.id.card_title)).setText(title+(route==null?"":"  ›"));TextView desc=c.findViewById(R.id.card_detail);desc.setText(detail);if(detail.isEmpty())desc.setVisibility(View.GONE);if(route!=null){c.setTag("route:"+route);c.setOnClickListener(v->go(route));}add(parent,c,9);}
 void label(String s){TextView v=text(s,16,INK,true);v.setPadding(0,dp(9),0,dp(8));add(body,v,2);}
 void heading(String section,String title,String sub){View v=getLayoutInflater().inflate(R.layout.page_heading,body,false);((TextView)v.findViewById(R.id.section)).setText(section);((TextView)v.findViewById(R.id.title)).setText(title);((TextView)v.findViewById(R.id.subtitle)).setText(sub);body.addView(v);}
 void navButton(String label,String target){TextView v=text(label,13, target.equals(current)?GREEN:MUTED,true);v.setGravity(Gravity.CENTER);v.setTag("route:"+target);v.setOnClickListener(x->go(target));nav.addView(v,new LinearLayout.LayoutParams(0,-1,1));}
 void header(){top.removeAllViews();nav.removeAllViews();TextView back=text("‹",30,GREEN,true);back.setGravity(Gravity.CENTER);back.setOnClickListener(v->onBackPressed());top.addView(back,lp(dp(44),-1));TextView title=text("HITEL  ·  학습교실",17,INK,true);title.setGravity(Gravity.CENTER_VERTICAL);top.addView(title,new LinearLayout.LayoutParams(0,-1,1));TextView menu=action("전체 화면",()->go("catalog"),false);menu.setTag("route:catalog");top.addView(menu,lp(-2,-2));navButton("교실","c_home");navButton("클래스","c_classes");navButton("학습 도구","tools");navButton("내 기록","c_profile");}
 void render(String id){if(!pages.containsKey(id)&&!id.startsWith("index_")&&!id.equals("catalog")&&!id.equals("tools"))throw new IllegalArgumentException(id);current=id;body.removeAllViews();header();scroll.scrollTo(0,0);
  if(id.equals("tools")||id.equals("catalog")){heading("학습교실",id.equals("tools")?"학습 도구":"전체 화면 목록",id.equals("tools")?"교실에서 모든 학습 도구로 이동하세요.":"영역별 화면 시안 · 실제 서비스 연결 없음");for(int i=0;i<MODULES.length;i++)card(body,NAMES[i],DESCS[i],id.equals("catalog")?"index_"+MODULES[i]:START[i]);return;}
  if(id.startsWith("index_")){String m=id.substring(6);heading("화면 목록",NAMES[moduleIndex(m)],"이 영역의 모든 준비된 UI 시안");for(Page p:pages.values())if(p.module.equals(m))card(body,p.title,p.sub,p.id);return;}
  Page p=pages.get(id);heading(NAMES[moduleIndex(p.module)],p.title,p.sub);
  switch(p.kind){
   case "home":home(p);break;
   case "form":for(String r:p.rows){String[] a=parts(r);label(a[0]);EditText e=new EditText(this);e.setSingleLine(false);e.setTextSize(16);e.setHint(a.length>1?a[1]:"입력");e.setBackground(bg(WHITE,12));e.setPadding(dp(14),dp(10),dp(14),dp(10));add(body,e,10);}break;
   case "search":EditText search=new EditText(this);search.setHint("검색어를 입력하세요");search.setTextSize(15);search.setPadding(dp(14),dp(10),dp(14),dp(10));search.setBackground(bg(WHITE,12));add(body,search,14);rows(p);break;
   case "problem":card(body,p.rows[0],"문제 · 예시",null);for(int i=1;i<p.rows.length;i++){TextView opt=action(i+".  "+p.rows[i],()->{},false);opt.setOnClickListener(v->{v.setBackground(bg(GREEN,12));opt.setTextColor(WHITE);});add(body,opt,8);}break;
   case "choice":for(String r:p.rows){CheckBox c=new CheckBox(this);c.setText(r);c.setTextColor(INK);c.setTextSize(16);c.setPadding(dp(10),dp(8),dp(10),dp(8));c.setBackground(bg(WHITE,12));add(body,c,8);}break;
   case "stats":for(String r:p.rows){String[] a=parts(r);card(body,a[0],a.length>1?a[1]:"",null);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);int value=65;try{if(a.length>1&&a[1].endsWith("%"))value=Integer.parseInt(a[1].replace("%",""));}catch(Exception ignored){}bar.setProgress(value);add(body,bar,12);}break;
   case "chat":for(String r:p.rows){String[] a=parts(r);TextView bubble=text(a[0]+"\n"+(a.length>1?a[1]:""),16,INK,false);bubble.setPadding(dp(16),dp(13),dp(16),dp(13));bubble.setBackground(bg(a[0].equals("나")?PALE:WHITE,16));add(body,bubble,12);}EditText msg=new EditText(this);msg.setHint("질문을 입력하세요");msg.setTextSize(15);add(body,msg,12);break;
   case "steps":int i=0;for(String r:p.rows){String[] a=parts(r);card(body,String.format("%02d  %s",++i,a[0]),a.length>1?a[1]:"",null);}break;
   case "graph":case "geometry":case "board": case "camera":case "audio":case "calendar":case "calculator": Visual visual=new Visual(this,p.kind);LinearLayout.LayoutParams dims=lp(-1,dp(p.kind.equals("calendar")?240:210));dims.bottomMargin=dp(14);body.addView(visual,dims);rows(p);if(p.kind.equals("calculator")){String[] keys={"7","8","9","×","4","5","6","÷","1","2","3","−","0",".","=","+"};for(int k=0;k<4;k++){LinearLayout line=new LinearLayout(this);for(int j=0;j<4;j++){TextView t=action(keys[k*4+j],()->{},false);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,-2,1);q.setMargins(dp(2),dp(2),dp(2),dp(2));line.addView(t,q);}body.addView(line);}}break;
   case "flash":String[] first=parts(p.rows[0]);TextView word=text(first[0]+"\n\n"+(first.length>1?first[1]:""),24,GREEN,true);word.setGravity(Gravity.CENTER);word.setPadding(dp(12),dp(40),dp(12),dp(40));word.setBackground(bg(WHITE,20));add(body,word,14);for(int a=1;a<p.rows.length;a++){String[] r=parts(p.rows[a]);card(body,r[0],r.length>1?r[1]:"",null);}break;
   default:rows(p);break;
  }
  ArrayList<Page> same=new ArrayList<>();for(Page x:pages.values())if(x.module.equals(p.module))same.add(x);int pos=same.indexOf(p);
  if(pos+1<same.size())btn(body,"다음 화면 · "+same.get(pos+1).title,same.get(pos+1).id,true);
  btn(body,NAMES[moduleIndex(p.module)]+" 화면 목록","index_"+p.module,false);
  TextView foot=text("UI 시안 · 예시 데이터 · 실제 서비스 기능 미연결",11,MUTED,false);foot.setGravity(Gravity.CENTER);add(body,foot,0);
 }
 void rows(Page p){for(String r:p.rows){String[] a=parts(r);card(body,a[0],a.length>1?a[1]:"",null);}}
 void home(Page p){String[] rts;
  switch(p.module){case "class":rts=new String[]{"c_detail","c_notice","c_tasks","c_progress"};break;case "pulda":rts=new String[]{"p_problem","p_exam","p_wrong","p_stats"};break;case "qanda":rts=new String[]{"q_camera","q_text","q_history","q_bookmark"};break;case "math":rts=p.id.equals("s_home")?new String[]{"s_capture","s_editor","s_history"}:new String[]{"m_graph","m_geometry","m_3d","m_cas","m_probability","s_home"};break;case "vocab":rts=new String[]{"v_word","v_grammar","v_review","v_progress"};break;case "speak":rts=new String[]{"e_lesson","e_conversation","e_pronounce"};break;case "gauth":rts=new String[]{"g_camera","g_voice","g_board"};break;default:rts=new String[]{"n_sources","n_sources","n_create"};}
  for(int i=0;i<p.rows.length;i++){String[] a=parts(p.rows[i]);card(body,a[0],a.length>1?a[1]:"",i<rts.length?rts[i]:null);}
  if(p.module.equals("class")){label("함께 공부하기");btn(body,"내 클래스","c_classes",true);label("학습 영역");for(int i=1;i<MODULES.length;i++)card(body,NAMES[i],DESCS[i],START[i]);}
 }
 class Visual extends View{String kind;Paint p=new Paint(3);Visual(Context c,String k){super(c);kind=k;setBackground(bg(WHITE,16));}void line(Canvas c,float a,float b,float x,float y,int color,float width){p.setColor(color);p.setStrokeWidth(width);c.drawLine(a,b,x,y,p);}protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();p.setStyle(Paint.Style.FILL);p.setColor(GREEN);p.setTextSize(dp(15));
  if(kind.equals("graph")){for(int i=1;i<10;i++)line(c,w*i/10,0,w*i/10,h,0xffE4EBE6,1);for(int i=1;i<8;i++)line(c,0,h*i/8,w,h*i/8,0xffE4EBE6,1);line(c,w/2,0,w/2,h,MUTED,2);line(c,0,h/2,w,h/2,MUTED,2);Path q=new Path();for(int i=0;i<=100;i++){float x=w*i/100,y=h*.8f-(float)Math.pow((i-50)/50.0,2)*h*.77f;if(i==0)q.moveTo(x,y);else q.lineTo(x,y);}p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(3));p.setColor(GREEN);c.drawPath(q,p);p.setStyle(Paint.Style.FILL);}
  else if(kind.equals("geometry")){line(c,w*.2f,h*.75f,w*.5f,h*.18f,GREEN,dp(3));line(c,w*.5f,h*.18f,w*.8f,h*.75f,GREEN,dp(3));line(c,w*.8f,h*.75f,w*.2f,h*.75f,GREEN,dp(3));c.drawText("A",w*.47f,h*.14f,p);c.drawText("B",w*.15f,h*.83f,p);c.drawText("C",w*.8f,h*.83f,p);}
  else if(kind.equals("calendar")){String[] day={"월","화","수","목","금","토","일"};for(int j=0;j<7;j++)c.drawText(day[j],w*(j+.3f)/7,h*.1f,p);for(int i=0;i<31;i++){p.setColor(i==5?GREEN:INK);c.drawText(""+(i+1),w*(i%7+.3f)/7,h*(i/7+1.6f)/6,p);}}
  else if(kind.equals("audio")){for(int i=0;i<28;i++){float x=w*(i+1)/30,amp=dp(8)+(float)Math.abs(Math.sin(i*.47))*h*.3f;line(c,x,h/2-amp/2,x,h/2+amp/2,GREEN,dp(3));}c.drawText("00:00     /     00:30",w*.28f,h*.84f,p);}
  else if(kind.equals("board")||kind.equals("calculator")){p.setTextSize(dp(25));c.drawText("2x + 5 = 17",w*.12f,h*.33f,p);c.drawText("2x = 12",w*.12f,h*.57f,p);c.drawText("x = 6",w*.12f,h*.79f,p);}
  else {p.setColor(0xffCCDCD1);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawRoundRect(w*.16f,h*.15f,w*.84f,h*.8f,dp(10),dp(10),p);p.setStyle(Paint.Style.FILL);p.setColor(GREEN);c.drawText("문제 영역",w*.38f,h*.50f,p);}
 }}
}
