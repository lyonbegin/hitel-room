import pathlib, re, subprocess, time, xml.etree.ElementTree as ET

out = pathlib.Path("screenshots")
def adb(*args):
    return subprocess.check_output(["adb",*args],timeout=40)

def find(name, phrase, tap=False):
    for i in range(3):
        time.sleep(2)
        (out / (name+".png")).write_bytes(adb("exec-out","screencap","-p"))
        adb("shell","uiautomator","dump","/sdcard/view.xml")
        xml = adb("exec-out","cat","/sdcard/view.xml")
        (out / (name+".xml")).write_bytes(xml)
        for node in ET.fromstring(xml).iter():
            if phrase not in node.get("text",""):continue
            if phrase=="32" and node.get("text")!=phrase:continue
            if tap:
                a,b,c,d=map(int,re.findall(r"\d+",node.get("bounds")))
                adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            print("PASS",name,phrase)
            return
    raise AssertionError(phrase)

try:
    find("home","연습 마을",True)
    time.sleep(7)
    find("game","문제 풀기",True)
    find("quiz","32",True)
    find("earned","몬 한 마리가 마을로")
    adb("shell","input","keyevent","4")
    time.sleep(1)
    adb("shell","am","force-stop","com.hitel.ssam.village")
    adb("shell","am","start","-W","-n","com.hitel.ssam.village/com.hitel.ssam.MainActivity")
    find("restored","몬 2마리")
finally:
    (out / "crash.txt").write_bytes(adb("logcat","-b","crash","-d"))
