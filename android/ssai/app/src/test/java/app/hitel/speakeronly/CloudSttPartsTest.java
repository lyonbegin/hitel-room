package app.hitel.speakeronly;

import static org.junit.Assert.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class CloudSttPartsTest {
  /** A tone stands for speech, faint noise for a pause. */
  private static byte[] sound(double seconds,int loud){
    int n=(int)(seconds*16000);byte[] b=new byte[n*2];java.util.Random r=new java.util.Random(7);
    for(int i=0;i<n;i++){int v=(int)(Math.sin(i*.12)*loud)+r.nextInt(41)-20;b[i*2]=(byte)v;b[i*2+1]=(byte)(v>>8);}
    return b;
  }
  private static List<byte[]> feed(SpeechCutter c,byte[] pcm){
    List<byte[]> out=new ArrayList<>();
    for(int at=0;at<pcm.length;at+=1000)out.addAll(c.add(java.util.Arrays.copyOfRange(pcm,at,Math.min(pcm.length,at+1000))));
    return out;
  }
  @Test public void cutsAtPausesAndNotInSilence(){
    SpeechCutter c=new SpeechCutter();
    assertTrue(feed(c,sound(3,0)).isEmpty());
    List<byte[]> one=feed(c,sound(2,4000));one.addAll(feed(c,sound(1,0)));
    assertEquals(1,one.size());
    double s=one.get(0).length/32000.0;assertTrue("length "+s,s>2&&s<3.2);
    assertNull(c.flush());
    feed(c,sound(1.5,4000));assertNotNull("the last words are not lost",c.flush());
  }
  @Test public void longSpeechIsCutSoCaptionsKeepUp(){assertTrue(feed(new SpeechCutter(),sound(25,4000)).size()>=2);}
  @Test public void sendsAWavAndReadsTheText()throws Exception {
    HttpServer s=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);final String[] got=new String[2];
    s.createContext("/t",x->{got[0]=new String(x.getRequestBody().readAllBytes(),StandardCharsets.ISO_8859_1);got[1]=x.getRequestHeaders().getFirst("Authorization");
      byte[] r="{\"text\":\" Can I pay by card? \"}".getBytes(StandardCharsets.UTF_8);x.sendResponseHeaders(200,r.length);x.getResponseBody().write(r);x.close();});
    s.createContext("/bad",x->{x.sendResponseHeaders(401,-1);x.close();});
    s.start();
    try{
      String base="http://127.0.0.1:"+s.getAddress().getPort();
      assertEquals("Can I pay by card?",new CloudTranscriber(base+"/t","k","hint").transcribe(SpeechCutter.wav(sound(.1,100))));
      assertTrue(got[0].contains("name=\"model\"")&&got[0].contains("gpt-transcribe")&&got[0].contains("RIFF")&&got[0].contains("call.wav"));
      assertEquals("Bearer k",got[1]);
      try{new CloudTranscriber(base+"/bad","k","").transcribe(new byte[2]);fail();}catch(java.io.IOException e){assertEquals("HTTP 401",e.getMessage());}
    }finally{s.stop(0);}
  }
}
