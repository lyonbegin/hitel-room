"""Open all four preserved engines from one real persistent native bookshelf."""
import re, subprocess as sp, time, xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image
root=Path("evidence");root.mkdir(exist_ok=True)
pkg="org.readium.r2reader"
def adb(*args,binary=False):
    return sp.check_output(["adb",*args],stderr=sp.STDOUT,text=not binary,timeout=60)
def dump():
    adb("shell","rm","-f","/sdcard/window.xml")
    adb("shell","uiautomator","dump","/sdcard/window.xml")
    s=adb("shell","cat","/sdcard/window.xml")
    t=ET.fromstring(s)
    (root/"last-ui.xml").write_text(s)
    return t
def nodes(t,rid):
    return [n for n in t.iter("node") if n.get("resource-id","").endswith("/"+rid)]
def wait(fn,desc,seconds=90):
    end=time.monotonic()+seconds
    while time.monotonic()<end:
        try:
            r=fn()
            if r is not None and r is not False:return r
        except (sp.SubprocessError,ET.ParseError):pass
        time.sleep(1)
    raise RuntimeError("Timeout: "+desc)
def snap(name):
    p=root/(name+".png")
    p.write_bytes(adb("exec-out","screencap","-p",binary=True))
    return p
def click(n):
    a,b,c,d=map(int,re.findall(r"\d+",n.attrib["bounds"]))
    adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
def titles():
    return {n.get("text",""):n for n in nodes(dump(),"bookshelf_titleText") if n.get("text")}
def foreground(name):
    return any(name in l and "ResumedActivity" in l for l in adb("shell","dumpsys","activity","activities").splitlines())
def dismiss():
    for n in nodes(dump(),"ok"):
        if n.get("resource-id")=="android:id/ok" and n.get("text")=="Got it":click(n)
def text_present(text):
    dismiss()
    return any(text in n.get("text","") for n in dump().iter("node"))
def red_page():
    im=Image.open(snap("render-probe")).convert("RGB")
    im.thumbnail((160,160))
    pixels=list(im.getdata())
    return sum(r>150 and g<90 and b<90 for r,g,b in pixels)/len(pixels)>.12
def audio_pos():
    for n in nodes(dump(),"timelinePosition"):
        nums=re.findall(r"\d+",n.get("text",""))
        if nums:
            val=0
            for x in nums:val=val*60+int(x)
            return val
    return None
formats=[("epub","application/epub+zip","EpubReaderInitData"),("pdf","application/pdf","PdfReaderInitData"),("cbz","application/vnd.comicbook+zip","ImageReaderInitData"),("zab","application/audiobook+zip","MediaReaderInitData")]
seen=set()
try:
    adb("install","-r","upstream.apk")
    adb("shell","pm","clear",pkg)
    adb("logcat","-c")
    adb("shell","settings","put","secure","immersive_mode_confirmations","confirmed")
    adb("shell","pm","grant",pkg,"android.permission.POST_NOTIFICATIONS")
    adb("reverse","tcp:8765","tcp:8765")
    for ext,mime,engine in formats:
        adb("shell","am","start","-W","-a","android.intent.action.VIEW","-d",f"http://127.0.0.1:8765/sample.{ext}","-t",mime,"-n",pkg+"/org.readium.r2.testapp.utils.ImportActivity")
        def new_title():
            t=titles()
            added=set(t)-seen
            return next(iter(added)) if len(added)==1 else None
        title=wait(new_title,"new persistent library item "+ext)
        seen.add(title)
        snap("shelf-"+ext)
        adb("logcat","-c")
        click(wait(lambda:titles().get(title),"book card "+ext))
        wait(lambda:foreground("ReaderActivity"),"reader "+ext)
        wait(lambda:("engine="+engine) in adb("logcat","-d","-s","HITEL_READER_HUB:I"),"hub dispatch "+engine)
        (root/("hub-"+ext+".txt")).write_text(adb("logcat","-d","-s","HITEL_READER_HUB:I"))
        if ext=="epub":
            wait(lambda:text_present("EPUB FIRST CHAPTER MARKER"),"EPUB body")
        elif ext in ("pdf","cbz"):
            wait(red_page,"rendered red page "+ext)
        else:
            p0=wait(audio_pos,"audio position")
            def advancing():
                p=audio_pos()
                return p if p is not None and p>p0 else None
            try:wait(advancing,"audio advances",20)
            except RuntimeError:
                click(wait(lambda:next(iter(nodes(dump(),"playPause")),None),"audio play"))
                wait(advancing,"audio advances after play",45)
        snap("reader-"+ext)
        print("SHELF_ENGINE_OPEN_PASS",ext,engine,title,flush=True)
        adb("shell","input","keyevent","4")
        wait(lambda:foreground("MainActivity"),"back to library "+ext)
        wait(lambda:seen.issubset(set(titles())),"library retains imported items")
    adb("shell","am","force-stop",pkg)
    adb("shell","am","start","-W","-n",pkg+"/org.readium.r2.testapp.MainActivity")
    wait(lambda:len(seen)==4 and seen.issubset(set(titles())),"all four books survive process restart")
    snap("persistent-four-book-shelf")
    print("SHARED_BOOKSHELF_FOUR_ENGINES_PERSISTENCE_PASS",flush=True)
finally:
    try:snap("final")
    except Exception:pass
    for n,args in [("logcat.txt",("logcat","-d")),("activity-final.txt",("shell","dumpsys","activity","activities"))]:
        try:(root/n).write_text(adb(*args))
        except Exception:pass
