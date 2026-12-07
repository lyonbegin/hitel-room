"""Black-box checks of unmodified upstream reader features. Test-only loopback import."""
import re, subprocess as sp, time, sys, xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image
mode = sys.argv[1]
root = Path("evidence"); root.mkdir(exist_ok=True)
pkg = "org.readium.r2reader"
def adb(*args, binary=False):
    return sp.check_output(["adb",*args], stderr=sp.STDOUT, text=not binary, timeout=45)
def dump():
    adb("shell","rm","-f","/sdcard/window.xml")
    adb("shell","uiautomator","dump","/sdcard/window.xml")
    data = adb("shell","cat","/sdcard/window.xml")
    (root/"last-ui.xml").write_text(data)
    return ET.fromstring(data)
def node(tree, name):
    return next((n for n in tree.iter("node") if n.get("resource-id","").endswith(":"+name) or n.get("resource-id","").endswith("/"+name)), None)
def wait(fn, desc, seconds=75):
    end=time.monotonic()+seconds
    while time.monotonic()<end:
        try:
            v=fn()
            if v is not None and v is not False: return v
        except (sp.CalledProcessError, sp.TimeoutExpired, ET.ParseError) as exc:
            print("UI_PROBE_RETRY", repr(exc), flush=True)
        time.sleep(1)
    raise RuntimeError("Timeout: "+desc)
def click(n):
    a,b,c,d=map(int,re.findall(r"\d+",n.attrib["bounds"]))
    adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
def snap(name):
    p=root/(name+".png");p.write_bytes(adb("exec-out","screencap","-p",binary=True));return p
def activity():
    s=adb("shell","dumpsys","activity","activities")
    (root/"activity.txt").write_text(s)
    return any("ReaderActivity" in line and ("ResumedActivity" in line or "mResumedActivity" in line) for line in s.splitlines())
def dismiss_immersive():
    tree=dump()
    for n in tree.iter("node"):
        if n.get("resource-id")=="android:id/ok" and n.get("text")=="Got it":
            snap("immersive-prompt")
            click(n)
            time.sleep(1)
            return True
    return False
def marker(s):
    dismiss_immersive()
    return any(s in (n.get("text","")+" "+n.get("content-desc","")) for n in dump().iter("node"))
def swipe(axis):
    s=adb("shell","wm","size"); w,h=map(int,re.findall(r"(\d+)x(\d+)",s)[-1])
    coords=(int(w*.82),h//2,int(w*.18),h//2) if axis=="horizontal" else (w//2,int(h*.8),w//2,int(h*.2))
    adb("shell","input","swipe",*map(str,coords),"450")
def color_present(color):
    im=Image.open(snap("comic-"+color)).convert("RGB"); im.thumbnail((200,200))
    pixels=list(im.getdata())
    count=sum(1 for r,g,b in pixels if (r>150 and g<90 and b<90) if color=="red") if color=="red" else sum(1 for r,g,b in pixels if b>150 and r<90 and g<90)
    return count/len(pixels)>.12
def media_state():
    data=adb("shell","dumpsys","media_session")
    (root/"media-session-current.txt").write_text(data)
    # Scope playback evidence to the reader's own session, not another app.
    # Android dumpsys may use named session headers instead of numbered headers.
    for block in re.split(r"(?m)^\s*(?:Session #\d+:|[^\n]*\(userId=\d+\))\s*$", data):
        if not re.search(r"(?m)^\s*package="+re.escape(pkg)+r"\s*$",block):
            continue
        m=re.search(r"PlaybackState\s*\{[^\n]*?state=(\d+)[^\n]*?position=(-?\d+)",block)
        if m and int(m.group(2))>=0:
            return tuple(map(int,m.groups()))
    print("AUDIO_SESSION_PROBE", "\n".join(line.strip() for line in data.splitlines() if "package=" in line or "PlaybackState" in line or "userId=" in line), flush=True)
    return None
def media_key(key):
    adb("shell","input","keyevent",key)
def playing():
    state=media_state()
    return state if state and state[0]==3 else None
def paused():
    state=media_state()
    return state if state and state[0]==2 else None

try:
    adb("install","-r","upstream.apk")
    adb("shell","pm","clear",pkg)
    adb("shell","settings","put","secure","immersive_mode_confirmations","confirmed")
    adb("shell","pm","grant",pkg,"android.permission.POST_NOTIFICATIONS")
    adb("reverse","tcp:8765","tcp:8765")
    ext,mime={"epub":("epub","application/epub+zip"),"comic":("cbz","application/vnd.comicbook+zip"),"audio":("zab","application/audiobook+zip")}[mode]
    adb("shell","am","start","-W","-a","android.intent.action.VIEW","-d",f"http://127.0.0.1:8765/sample.{ext}","-t",mime,"-n",pkg+"/org.readium.r2.testapp.utils.ImportActivity")
    card=wait(lambda:node(dump(),"bookshelf_cardView"),"upstream bookshelf import")
    snap("bookshelf")
    click(card)
    wait(activity,"actual reader foreground activity")
    time.sleep(2)
    wait(lambda: (dismiss_immersive(), True)[1], "initial reader UI probe", 90)
    snap("reader-open")
    if mode=="epub":
        wait(lambda:marker("EPUB FIRST CHAPTER MARKER"),"first chapter rendered and accessible")
        snap("chapter-one")
        swipe("horizontal")
        time.sleep(2)
        wait(lambda:marker("EPUB SECOND CHAPTER MARKER"),"second chapter rendered and accessible")
        snap("chapter-two")
        print("EPUB_RENDER_AND_NAVIGATION_PASS",flush=True)
    elif mode=="comic":
        wait(lambda:color_present("red"),"rendered first comic page pixels")
        for axis in ["horizontal","vertical","horizontal"]:
            swipe(axis);time.sleep(2)
            if color_present("blue"):break
        wait(lambda:color_present("blue"),"rendered second comic page pixels",25)
        print("COMIC_RENDER_AND_NAVIGATION_PASS",flush=True)
    else:
        control=wait(lambda:node(dump(),"playPause"),"original audio controls")
        initial=media_state()
        if not initial or initial[0]!=3:
            click(control)
        print("AUDIO_PLAY_REQUESTED",flush=True)
        p0=wait(playing,"playing MediaSession")[1]
        time.sleep(4)
        p1=wait(playing,"playing MediaSession after delay")[1]
        snap("playing")
        media_key("KEYCODE_MEDIA_PAUSE")
        a=wait(paused,"paused MediaSession")[1]
        time.sleep(3)
        b=wait(paused,"stable paused MediaSession")[1]
        assert a>p0 and abs(a-b)<=1000,(p0,p1,a,b)
        media_key("KEYCODE_MEDIA_PLAY")
        wait(playing,"resumed MediaSession")
        time.sleep(4)
        media_key("KEYCODE_MEDIA_PAUSE")
        c=wait(paused,"position after resumed playback")[1]
        assert c>b,(b,c)
        snap("resumed-playback-evidence")
        print(f"AUDIO_PLAY_PAUSE_RESUME_PASS positions_ms={p0},{p1},{a},{b},{c}",flush=True)

finally:
    try: snap("final")
    except Exception: pass
    for name,args in [("logcat.txt",("logcat","-d")),("activity-final.txt",("shell","dumpsys","activity","activities")),("media-session.txt",("shell","dumpsys","media_session"))]:
        try:(root/name).write_text(adb(*args))
        except Exception:pass
