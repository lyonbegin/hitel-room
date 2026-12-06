"""End-to-end UI test for the installable native bookstore + four original readers."""
import re, subprocess as sp, time, xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image

PKG="org.readium.r2reader"
ROOT=Path("hitel-ui-evidence")
ROOT.mkdir(exist_ok=True)

def adb(*args,binary=False,timeout=60):
    return sp.check_output(["adb",*args],stderr=sp.STDOUT,text=not binary,timeout=timeout)

def dump():
    adb("shell","rm","-f","/sdcard/hitel-window.xml")
    adb("shell","uiautomator","dump","/sdcard/hitel-window.xml")
    raw=adb("shell","cat","/sdcard/hitel-window.xml")
    (ROOT/"last-ui.xml").write_text(raw)
    return ET.fromstring(raw)

def nodes():
    return list(dump().iter("node"))

def find_text(value):
    for n in nodes():
        if value in (n.get("text","") or ""):
            return n
    return None

def find_desc(value):
    for n in nodes():
        if value == n.get("content-desc",""):
            return n
    return None

def wait(fn,description,seconds=120):
    end=time.monotonic()+seconds
    last=None
    while time.monotonic()<end:
        try:
            v=fn()
            if v is not None and v is not False:return v
        except Exception as e:last=e
        time.sleep(1)
    raise RuntimeError("Timeout: "+description+"; last="+repr(last))

def tap(node):
    a,b,c,d=map(int,re.findall(r"\d+",node.attrib["bounds"]))
    adb("shell","input","tap",str((a+c)//2),str((b+d)//2))

def screen_size():
    s=adb("shell","wm","size")
    m=re.findall(r"(\d+)x(\d+)",s)
    return tuple(map(int,m[-1])) if m else (1080,1920)

def visible(node):
    try:
        x1,y1,x2,y2=map(int,re.findall(r"\d+",node.attrib["bounds"]))
        w,h=screen_size()
        return x2>0 and x1<w and y2>0 and y1<h-90 and y2>y1
    except Exception:
        return False

def scroll_to(predicate,description,max_swipes=8):
    w,h=screen_size()
    # Search in both directions because cards are ordered by last import/read time.
    for direction in ("down","up"):
        for i in range(max_swipes+1):
            n=predicate()
            if n is not None and visible(n):
                return n
            if i==max_swipes:
                break
            y1,y2=(int(h*.78),int(h*.38)) if direction=="down" else (int(h*.38),int(h*.78))
            adb("shell","input","swipe",str(w//2),str(y1),str(w//2),str(y2),"420")
            time.sleep(.35)
    raise RuntimeError("Not visible after scrolling both directions: "+description)

def tap_text(value):
    tap(scroll_to(lambda:find_text(value),"text "+value))

def tap_desc(value):
    tap(scroll_to(lambda:find_desc(value),"content description "+value))

def screenshot(name):
    data=adb("exec-out","screencap","-p",binary=True)
    (ROOT/(name+".png")).write_bytes(data)
    return ROOT/(name+".png")

def resumed(activity):
    s=adb("shell","dumpsys","activity","activities")
    return any(activity in line and ("ResumedActivity" in line or "mResumedActivity" in line) for line in s.splitlines())

def red_pixels(path):
    im=Image.open(path).convert("RGB")
    im.thumbnail((180,180))
    p=list(im.getdata())
    return sum(r>150 and g<95 and b<95 for r,g,b in p)/len(p)

def audio_advancing():
    s=adb("logcat","-d","-s","AudioReaderFragment:V")
    (ROOT/"audio-callbacks.log").write_text(s)
    points=[]
    for line in s.splitlines():
        m=re.search(r"onPlaybackChanged Playback\(state=Ready, playWhenReady=true, index=(\d+), offset=([^,]+),",line)
        if not m:continue
        vals=re.findall(r"(\d+(?:\.\d+)?)(ms|h|m|s)\b",m.group(2))
        if vals:
            sec=sum(float(v)*{"h":3600,"m":60,"s":1,"ms":.001}[u] for v,u in vals)
            points.append((int(m.group(1)),sec))
    if len(points)<2:return None
    last=points[-1]
    return last if any(i==last[0] and last[1]-t>=1.0 for i,t in points[:-1]) else None

def open_reader(title,engine,format_key):
    tap_desc("도서 "+title)
    wait(lambda:find_text("도서 정보"),"book detail "+title)
    screenshot("detail-"+format_key)
    assert find_text("도서 정보") is not None
    # The read button sits below the fold; scroll the real detail view before tapping.
    tap_text("읽기 시작")
    wait(lambda:resumed("ReaderActivity"),"original ReaderActivity "+format_key,90)
    log=wait(lambda:(lambda x:x if "OPEN_OK" in x and "engine="+engine in x else None)(adb("logcat","-d","-s","HITEL_READER_HUB:I")),"original reader engine dispatch "+engine,60)
    (ROOT/("hub-"+format_key+".log")).write_text(log)
    if format_key=="epub":
        wait(lambda:(lambda first:first if first is not None else find_text("EPUB SECOND CHAPTER MARKER"))(find_text("EPUB FIRST CHAPTER MARKER")),"EPUB actual body",90)
    elif format_key in ("pdf","cbz"):
        wait(lambda:(lambda p:p if red_pixels(p)>.08 else None)(screenshot("reader-"+format_key)),"rendered colored "+format_key+" page",60)
    else:
        try:
            wait(audio_advancing,"audiobook position advances in original player",15)
        except RuntimeError:
            play=wait(lambda:next((n for n in nodes() if n.get("resource-id","").endswith("/playPause")),None),"original audiobook play button",30)
            tap(play)
            wait(audio_advancing,"audiobook position advances after play",60)
        screenshot("reader-audio")
    print("APP_SCREEN_AND_READER_PASS",format_key,engine,flush=True)
    adb("shell","input","keyevent","4")
    wait(lambda:resumed("HitelMainActivity"),"return from reader "+format_key,60)
    tap_desc("뒤로")
    wait(lambda:find_desc("도서 "+title),"back to bookshelf "+title,30)

try:
    adb("install","-r","upstream.apk")
    adb("shell","pm","clear",PKG)
    adb("shell","settings","put","secure","immersive_mode_confirmations","confirmed")
    adb("shell","pm","grant",PKG,"android.permission.POST_NOTIFICATIONS")
    adb("logcat","-c")
    adb("shell","am","start","-W","-n",PKG+"/org.readium.r2.testapp.HitelMainActivity")
    wait(lambda:find_text("테스트 샘플 도서"),"native home screen",60)
    screenshot("01-home")
    tap_desc("내 서재")
    wait(lambda:find_text("총 4권"),"four seeded books in one bookshelf",60)
    screenshot("02-bookshelf")
    for title in ["샘플 EPUB","샘플 PDF","샘플 만화","샘플 오디오북"]:
        node=scroll_to(lambda t=title:find_desc("도서 "+t),"seeded sample "+title)
        assert node is not None,title
    print("NATIVE_HOME_AND_FOUR_BOOK_SHELF_PASS",flush=True)

    tap_desc("검색")
    field=wait(lambda:next((n for n in nodes() if n.get("class")=="android.widget.EditText"),None),"native search field")
    tap(field)
    adb("shell","input","text","PDF")
    adb("shell","input","keyevent","4")
    wait(lambda:find_desc("도서 샘플 PDF"),"search result filtered",45)
    assert find_desc("도서 샘플 EPUB") is None
    screenshot("03-search")
    print("NATIVE_SEARCH_FILTER_PASS",flush=True)

    tap_desc("내 서재")
    scroll_to(lambda:find_desc("도서 샘플 EPUB"),"return to bookshelf")
    open_reader("샘플 오디오북","MediaReaderInitData","audio")
    open_reader("샘플 만화","ImageReaderInitData","cbz")
    open_reader("샘플 PDF","PdfReaderInitData","pdf")
    open_reader("샘플 EPUB","EpubReaderInitData","epub")

    # Verify library persistence after process death and relaunch.
    adb("shell","am","force-stop",PKG)
    adb("shell","am","start","-W","-n",PKG+"/org.readium.r2.testapp.HitelMainActivity")
    tap_desc("내 서재")
    wait(lambda:find_text("총 4권"),"four books survive app restart",90)
    for title in ["샘플 오디오북","샘플 만화","샘플 PDF","샘플 EPUB"]:
        scroll_to(lambda t=title:find_desc("도서 "+t),"persistent book "+title)
    screenshot("04-persistent-bookshelf")
    print("NATIVE_APP_SHELL_FOUR_READERS_AND_PERSISTENCE_PASS",flush=True)
finally:
    try:screenshot("final")
    except Exception:pass
    try:(ROOT/"logcat.txt").write_text(adb("logcat","-d"))
    except Exception:pass
    try:(ROOT/"activity.txt").write_text(adb("shell","dumpsys","activity","activities"))
    except Exception:pass
