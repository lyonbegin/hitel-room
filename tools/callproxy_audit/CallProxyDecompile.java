// @category CallProxy
import ghidra.app.script.GhidraScript;
import ghidra.app.decompiler.*;
import ghidra.program.model.listing.*;
import java.io.*;
import java.nio.file.*;
public class CallProxyDecompile extends GhidraScript {
 public void run() throws Exception {
  File dest=new File(getScriptArgs()[0]); dest.mkdirs();
  DecompInterface di=new DecompInterface(); di.openProgram(currentProgram);
  int total=0,ok=0,failed=0;
  try(PrintWriter idx=new PrintWriter(new File(dest,"functions.tsv"));PrintWriter src=new PrintWriter(new File(dest,"decompiled.c"))){
   idx.println("entry\tname\tbody_size\tparameters\treturn_type\tdecompiled");
   FunctionIterator fi=currentProgram.getFunctionManager().getFunctions(true);
   while(fi.hasNext()&&!monitor.isCancelled()){
    Function f=fi.next();total++;
    DecompileResults r=di.decompileFunction(f,15,monitor);boolean pass=r.decompileCompleted()&&r.getDecompiledFunction()!=null;
    idx.println(f.getEntryPoint()+"\t"+f.getName()+"\t"+f.getBody().getNumAddresses()+"\t"+f.getParameterCount()+"\t"+f.getReturnType()+"\t"+pass);
    if(pass){ok++;src.println("// "+f.getEntryPoint()+" "+f.getName());src.println(r.getDecompiledFunction().getC());}
    else {failed++;src.println("// failed "+f.getEntryPoint()+" "+r.getErrorMessage());}
   }
  }finally{di.dispose();}
  println("CALLPROXY_GHIDRA total="+total+" decompiled="+ok+" failed="+failed);
 }
}
