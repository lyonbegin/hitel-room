package app.hitel.speakeronly;

import static org.junit.Assert.*;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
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
    // One small server: the first request is answered with words, the second is refused.
    final String[] got={""};
    try(ServerSocket s=new ServerSocket(0,2,InetAddress.getByName("127.0.0.1"))){
      Thread t=new Thread(()->{
        for(String answer:new String[]{"200 OK\r\nContent-Length: 31\r\n\r\n{\"text\":\" Can I pay by card? \"} ","401 Unauthorized\r\nContent-Length: 0\r\n\r\n"})
          try(Socket c=s.accept()){
            InputStream in=c.getInputStream();StringBuilder all=new StringBuilder();byte[] x=new byte[65536];
            while(true){
              int head=all.indexOf("\r\n\r\n");
              if(head>0){java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?i)content-length: (\\d+)").matcher(all);if(m.find()&&all.length()>=head+4+Integer.parseInt(m.group(1)))break;}
              int n=in.read(x);if(n<0)break;all.append(new String(x,0,n,StandardCharsets.ISO_8859_1));
            }
            if(got[0].isEmpty())got[0]=all.toString();
            c.getOutputStream().write(("HTTP/1.1 "+answer.replaceFirst("\r\n","\r\nConnection: close\r\n")).getBytes(StandardCharsets.UTF_8));c.getOutputStream().flush();
          }catch(Exception e){return;}
      });
      t.start();
      String base="http://127.0.0.1:"+s.getLocalPort()+"/t";
      assertEquals("Can I pay by card?",new CloudTranscriber(base,"k","hint").transcribe(SpeechCutter.wav(sound(.1,100))));
      assertTrue(got[0].contains("name=\"model\"")&&got[0].contains("gpt-transcribe")&&got[0].contains("RIFF")&&got[0].contains("call.wav"));
      assertTrue(got[0].contains("Bearer k"));
      try{new CloudTranscriber(base,"k","").transcribe(new byte[2]);fail();}catch(java.io.IOException e){assertEquals("HTTP 401",e.getMessage());}
    }
  }

  @Test public void callSoundBecomes16kMono(){
    byte[] in=new byte[480*2*2]; // 10 ms of 48 kHz stereo at a steady level
    for(int i=0;i<in.length;i+=2){in[i]=(byte)(-300);in[i+1]=(byte)(-300>>8);}
    byte[] out=CallEars.shrink(in,48000,2);
    org.junit.Assert.assertEquals(160*2,out.length);
    for(int i=0;i<out.length;i+=2)org.junit.Assert.assertEquals(-300,(short)((out[i]&255)|(out[i+1]<<8)));
    org.junit.Assert.assertEquals(320,CallEars.shrink(new byte[882],44100,1).length);
  }
}
