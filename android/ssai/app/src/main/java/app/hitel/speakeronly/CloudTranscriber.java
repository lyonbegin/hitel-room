package app.hitel.speakeronly;

import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** One request to OpenAI's transcription endpoint. It hears any language, also several in one call. */
final class CloudTranscriber {
  static final String ENDPOINT="https://api.openai.com/v1/audio/transcriptions",MODEL="gpt-transcribe";
  private final String endpoint,key,hint;
  CloudTranscriber(String endpoint,String key,String hint){this.endpoint=endpoint;this.key=key;this.hint=hint;}

  String transcribe(byte[] wav)throws IOException {
    String mark="ssai"+Long.toHexString(System.nanoTime());
    ByteArrayOutputStream b=new ByteArrayOutputStream();
    field(b,mark,"model",MODEL);field(b,mark,"response_format","json");
    if(!hint.isEmpty())field(b,mark,"prompt",hint);
    text(b,"--"+mark+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"call.wav\"\r\nContent-Type: audio/wav\r\n\r\n");
    b.write(wav);text(b,"\r\n--"+mark+"--\r\n");
    HttpURLConnection c=(HttpURLConnection)new URL(endpoint).openConnection();
    try{
      c.setInstanceFollowRedirects(false);c.setRequestMethod("POST");c.setDoOutput(true);
      c.setConnectTimeout(8000);c.setReadTimeout(20000);
      c.setRequestProperty("Authorization","Bearer "+key);
      c.setRequestProperty("Content-Type","multipart/form-data; boundary="+mark);
      c.setFixedLengthStreamingMode(b.size());
      c.getOutputStream().write(b.toByteArray());
      int code=c.getResponseCode();
      if(code<200||code>299)throw new IOException("HTTP "+code);
      ByteArrayOutputStream r=new ByteArrayOutputStream();byte[] x=new byte[8192];
      try(InputStream in=c.getInputStream()){for(int n;(n=in.read(x))>0;)r.write(x,0,n);}
      return JsonParser.parseString(r.toString("UTF-8")).getAsJsonObject().get("text").getAsString().trim();
    }catch(RuntimeException bad){throw new IOException("INVALID_RESPONSE");}
    finally{c.disconnect();}
  }
  private static void field(ByteArrayOutputStream b,String mark,String name,String value)throws IOException {
    text(b,"--"+mark+"\r\nContent-Disposition: form-data; name=\""+name+"\"\r\n\r\n"+value+"\r\n");
  }
  private static void text(ByteArrayOutputStream b,String s)throws IOException {b.write(s.getBytes(StandardCharsets.UTF_8));}
}
