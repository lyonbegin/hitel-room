import json, os, pathlib, re, subprocess, sys, threading
import frida
out=pathlib.Path(os.environ["OUT_DIR"])
pkg=os.environ["TARGET_PACKAGE"]
mission=sys.argv[1]
device=frida.get_usb_device(timeout=15)
pid=int(subprocess.check_output(["adb","shell","pidof",pkg],text=True).split()[0])
session=device.attach(pid)
try:
    script=session.create_script("""
    rpc.exports = {
      snapshot() {
        return {pid: Process.id, arch: Process.arch,
          modules: Process.enumerateModules().map(m => ({name:m.name,size:m.size}))};
      }
    };
    """)
    script.load()
    snapshot=script.exports_sync.snapshot()
    assert snapshot["pid"]==pid and snapshot["modules"],snapshot
    (out/"runtime-modules.json").write_text(json.dumps(snapshot,indent=2))
    print("FRIDA_ATTACH_AND_RPC=PASS", "pid",pid,"modules",len(snapshot["modules"]))
finally:
    session.detach()
if mission=="M4":
    base=pathlib.Path("build/callproxy")
    def mangle(s):
        return "".join({"_":"_1",";":"_2","[":"_3","/":"_"}.get(c,c if c.isascii() and c.isalnum() else "_0%04x"%ord(c)) for c in s)
    exports={}
    for so in sorted(base.glob("*.so")):
        raw=subprocess.check_output(["readelf","--dyn-syms","--wide",str(so)],text=True)
        for line in raw.splitlines():
            cols=line.split()
            if len(cols)>7 and cols[6]!="UND" and cols[7].startswith("Java_"):
                exports.setdefault(cols[7].split("@")[0],[]).append(so.name)
    declarations=[]; invokes=[]; owners={}
    for f in sorted((base/"smali").rglob("*.smali")):
        owner=method=""
        for num,line in enumerate(f.read_text(errors="replace").splitlines(),1):
            if line.startswith(".class "): owner=line.split()[-1]
            if line.startswith(".method "):
                method=line.split()[-1]
                if " native " in line:
                    key=owner+"->"+method
                    short="Java_"+mangle(owner[1:-1])+"_"+mangle(method.split("(")[0])
                    long=short+"__"+mangle(method.split("(")[1].split(")")[0])
                    matched=sorted(set(exports.get(long,[])+exports.get(short,[])))
                    row={"java":key,"file":str(f.relative_to(base)),"line":num,"exports":matched,"short":short,"long":long}
                    declarations.append(row);owners[key]=row
            if re.match(r"\s*invoke-",line):
                match=re.search(r"(L[^;]+;->\S+)",line)
                if match: invokes.append((owner+"->"+method,match.group(1),str(f.relative_to(base)),num))
    edges=[{"caller":c,"callee":t,"file":f,"line":n,"native_libraries":owners[t]["exports"]} for c,t,f,n in invokes if t in owners]
    loaded={m["name"] for m in snapshot["modules"]}
    counts={"declarations":len(declarations),"java_invokes_to_native":len(edges),"export_mapped":sum(bool(r["exports"]) for r in declarations),"runtime_loaded_mapped_libraries":sorted(loaded&{s for r in declarations for s in r["exports"]})}
    (out/"jni-map.json").write_text(json.dumps({"counts":counts,"declarations":declarations,"edges":edges},indent=2))
    print("JNI_MAP",json.dumps(counts))
    assert declarations and edges and counts["export_mapped"],"No verified static JNI mapping"
    # No claim that every native method is mapped or executed.
    print("STATIC_JNI_MAPPING=PASS; DYNAMIC_CALL_EXECUTION=NOT_TESTED")
