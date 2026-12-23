package app.hitel.speakeronly;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

/** Cuts 16 kHz mono PCM16 where people pause, so that every piece can be recognised on its own. */
final class SpeechCutter {
  static final int RATE=16000,BLOCK=320*2; // 20 ms
  private static final int PAUSE=30,LONGEST=450,SHORTEST=15,LEAD=10; // blocks: 0.6 s, 9 s, 0.3 s, 0.2 s
  private final ByteArrayOutputStream held=new ByteArrayOutputStream();
  private final ByteArrayOutputStream piece=new ByteArrayOutputStream();
  private double floor=120;private int spoken,quiet,blocks;

  List<byte[]> add(byte[] pcm){
    List<byte[]> out=new ArrayList<>();
    held.write(pcm,0,pcm.length);
    byte[] all=held.toByteArray();int at=0;
    for(;at+BLOCK<=all.length;at+=BLOCK){byte[] cut=block(all,at);if(cut!=null)out.add(cut);}
    held.reset();held.write(all,at,all.length-at);
    return out;
  }
  byte[] flush(){return take();}
  void clear(){held.reset();piece.reset();spoken=quiet=blocks=0;}

  private byte[] block(byte[] b,int at){
    double sum=0;
    for(int i=at;i<at+BLOCK;i+=2){int v=(short)((b[i]&255)|(b[i+1]<<8));sum+=(double)v*v;}
    double level=Math.sqrt(sum/(BLOCK/2));
    // The floor follows a quiet line at once and a louder one slowly.
    floor=level<floor?Math.max(20,level*.5+floor*.5):Math.min(1500,floor*1.004+.2);
    boolean voice=level>Math.max(160,floor*2.6);
    piece.write(b,at,BLOCK);blocks++;
    if(voice){spoken++;quiet=0;}else quiet++;
    if(spoken==0&&blocks>LEAD){ // keep only a short lead before the first word
      byte[] p=piece.toByteArray();piece.reset();piece.write(p,p.length-LEAD*BLOCK,LEAD*BLOCK);blocks=LEAD;return null;
    }
    if(spoken>0&&(quiet>=PAUSE||blocks>=LONGEST))return take();
    return null;
  }
  private byte[] take(){
    byte[] p=spoken>=SHORTEST?piece.toByteArray():null;
    piece.reset();spoken=quiet=blocks=0;
    return p;
  }
  static byte[] wav(byte[] pcm){
    java.nio.ByteBuffer h=java.nio.ByteBuffer.allocate(44+pcm.length).order(java.nio.ByteOrder.LITTLE_ENDIAN);
    h.put("RIFF".getBytes()).putInt(36+pcm.length).put("WAVEfmt ".getBytes()).putInt(16).putShort((short)1).putShort((short)1)
      .putInt(RATE).putInt(RATE*2).putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(pcm.length).put(pcm);
    return h.array();
  }
}
