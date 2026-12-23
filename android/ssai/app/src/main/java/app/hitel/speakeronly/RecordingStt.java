package app.hitel.speakeronly;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;

/** What the app's own screens may ask of the recording recogniser. */
public final class RecordingStt {
  private RecordingStt(){}
  /** Set in the recogniser's own process for a call in another language; null means the Korean engine on the phone. */
  static volatile String cloudHint;
  /** The engine's program files are added only to the owner's build. */
  public static boolean engineBundled(Context context){
    try{
      if(!Arrays.asList(context.getAssets().list("ixio")).contains("ixio-original-sdk.jar"))return false;
    }catch(IOException missing){return false;}
    return new File(context.getApplicationInfo().nativeLibraryDir,"libaac-mdat-follow.so").isFile();
  }
  public static boolean modelReady(Context context){return IxioModelImporter.isReady(context);}
  public static String importModel(Context context,Uri zip)throws IOException {return IxioModelImporter.importZip(context,zip);}
}
