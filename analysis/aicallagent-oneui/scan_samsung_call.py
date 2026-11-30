import concurrent.futures as cf
import hashlib, json, os, re, subprocess, tempfile, zipfile
from pathlib import Path
from urllib.parse import urljoin, urlparse
import requests
from bs4 import BeautifulSoup

BASE = "https://www.apkmirror.com/apk/samsung-electronics-co-ltd/samsung-phone/"
# These are candidate APK families, not verified firmware / One UI mappings.
CANDIDATES = {
    "14.0.00.104": "samsung-phone-14-0-00-104-release/samsung-call-14-0-00-104-android-apk-download/",
    "14.5.00.50": "samsung-phone-14-5-00-50-release/samsung-call-14-5-00-50-android-apk-download/",
    "15.0.00.99": "samsung-phone-15-0-00-99-release/samsung-call-15-0-00-99-android-apk-download/",
    "15.2.00.62": "samsung-phone-15-2-00-62-release/samsung-call-15-2-00-62-android-apk-download/",
    "16.0.00.148": "samsung-call-16-0-00-148-release/samsung-call-16-0-00-148-android-apk-download/",
    "16.1.00.120": "samsung-call-16-1-00-120-release/samsung-call-16-1-00-120-android-apk-download/",
    "17.0.00.180": "samsung-call-17-0-00-180-release/samsung-call-17-0-00-180-android-apk-download/",
    "17.1.00.114": "samsung-call-17-1-00-114-release/samsung-call-17-1-00-114-android-apk-download/",
    "17.6.00.165": "samsung-call-17-6-00-165-release/samsung-call-17-6-00-165-android-apk-download/",
    "18.0.00.192": "samsung-call-18-0-00-192-release/samsung-call-18-0-00-192-android-apk-download/",
    "18.1.00.86": "samsung-call-18-1-00-86-release/samsung-call-18-1-00-86-android-apk-download/",
    "18.5.00.154": "samsung-call-18-5-00-154-release/samsung-call-18-5-00-154-android-apk-download/",
}
CANDIDATES.update({
    "firmware-A536BXXU4BVJG-oneui50000": "https://raw.githubusercontent.com/SelynCatto/samsung_a53x_dump/36de1bc4f9a9b3646809805b9feaf2f4396177e5/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk",
    "firmware-CYKJ": "https://github.com/DaDevMikey/projectcipher/releases/download/CYKJ/SamsungInCallUI.apk",
    "firmware-CYKD": "https://github.com/DaDevMikey/projectcipher/releases/download/CYKD/SamsungInCallUI.apk",
    "firmware-CYJO": "https://github.com/DaDevMikey/projectcipher/releases/download/CYJO/SamsungInCallUI.apk",
})
CANDIDATES.update({
  "firmware-S911BXXU1AWC8-oneui50100": "https://raw.githubusercontent.com/leddaz-dump-stash/samsung_dm1q_dump/dm1qxxx-user-13-TP1A.220624.014-S911BXXU1AWC8-release-keys/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk",
  "firmware-A546BXXS4AWF7-oneui50100": "https://raw.githubusercontent.com/leddaz-dump-stash/samsung_a54x_dump/a54xnaxx-user-13-TP1A.220624.014-A546BXXS4AWF7-release-keys/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk",
  "firmware-A346BXXS5BWL2-oneui60000": "https://raw.githubusercontent.com/Jiovanni-dump/samsung_a34x_dump/a34xxx-user-14-UP1A.231005.007-A346BXXS5BWL2-release-keys/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk",
  "firmware-A346EXXU8CXG8-oneui60100": "https://raw.githubusercontent.com/RandomPush/samsung_a34x_dump/a34xdxx-user-14-UP1A.231005.007-A346EXXU8CXG8-release-keys/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk",
  "firmware-A546EXXSFDYH1-oneui70000": "https://raw.githubusercontent.com/RandomPush/samsung_a54x_dump/a54xnsxx-user-15-AP3A.240905.015.A2-A546EXXSFDYH1-release-keys-/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk",
  "firmware-A566EXXU6BYI6-oneui80000": "https://raw.githubusercontent.com/RandomPush/samsung_a56x_dump/a56xnsxx-user-16-BP2A.250605.031.A3-A566EXXU6BYI6-release-keys-/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk",
  "firmware-A556EXXSDCZB5-oneui80000": "https://raw.githubusercontent.com/RandomPush/samsung_a55x_dump/a55xnsxx-user-16-BP2A.250605.031.A3-A556EXXSDCZB5-release-keys-/system/system/priv-app/SamsungInCallUI/SamsungInCallUI.apk"
})
FIRMWARE_PROPS = {
  "firmware-S911BXXU1AWC8-oneui50100": [
    50100,
    "https://github.com/leddaz-dump-stash/samsung_dm1q_dump/blob/dm1qxxx-user-13-TP1A.220624.014-S911BXXU1AWC8-release-keys/system/system/build.prop"
  ],
  "firmware-A546BXXS4AWF7-oneui50100": [
    50100,
    "https://github.com/leddaz-dump-stash/samsung_a54x_dump/blob/a54xnaxx-user-13-TP1A.220624.014-A546BXXS4AWF7-release-keys/system/system/build.prop"
  ],
  "firmware-A346BXXS5BWL2-oneui60000": [
    60000,
    "https://github.com/Jiovanni-dump/samsung_a34x_dump/blob/a34xxx-user-14-UP1A.231005.007-A346BXXS5BWL2-release-keys/system/system/build.prop"
  ],
  "firmware-A346EXXU8CXG8-oneui60100": [
    60100,
    "https://github.com/RandomPush/samsung_a34x_dump/blob/a34xdxx-user-14-UP1A.231005.007-A346EXXU8CXG8-release-keys/system/system/build.prop"
  ],
  "firmware-A546EXXSFDYH1-oneui70000": [
    70000,
    "https://github.com/RandomPush/samsung_a54x_dump/blob/a54xnsxx-user-15-AP3A.240905.015.A2-A546EXXSFDYH1-release-keys-/system/system/build.prop"
  ],
  "firmware-A566EXXU6BYI6-oneui80000": [
    80000,
    "https://github.com/RandomPush/samsung_a56x_dump/blob/a56xnsxx-user-16-BP2A.250605.031.A3-A566EXXU6BYI6-release-keys-/system/system/build.prop"
  ],
  "firmware-A556EXXSDCZB5-oneui80000": [
    80000,
    "https://github.com/RandomPush/samsung_a55x_dump/blob/a55xnsxx-user-16-BP2A.250605.031.A3-A556EXXSDCZB5-release-keys-/system/system/build.prop"
  ]
}
KNOWN = ["answer_fragment_container","call_time","ai_call_assist_button","text_call_button",
         "text_call_message_edit_text","primary_voice_call_again_button","remote_message",
         "local_message","text_call_submit_button"]
MATCH = re.compile(r"answer|accept|incoming|ringing|call_popup|callpopup|text_call|textcall|call_assist|bixby|remote_message|local_message|call_time|record|end_call|screen_call|screencall|screening|message|composer|edit_text|submit|send|assist|rtt|input|chat", re.I)
OUT = Path("oneui-evidence")
OUT.mkdir(exist_ok=True)
SDK = Path(os.environ["ANDROID_HOME"])
AAPT = sorted(SDK.glob("build-tools/*/aapt2"))[-1]
SIGN = AAPT.with_name("apksigner")
CERT = "34df0e7a9f1cf1892e45c056b4973cd81ccf148a4050d11aea4ac5a65f900a42"

def cmd(*args):
    return subprocess.check_output([str(a) for a in args], stderr=subprocess.STDOUT, text=True, timeout=90)

def fetch(url, target):
    # Follow only the site's ordinary, visible download links.
    # No attempts to bypass challenges, login or access controls.
    with requests.Session() as s:
        for step in range(4):
            with s.get(url, timeout=(12,35), stream=True) as r:
                print("HTTP", step, r.status_code, urlparse(r.url).netloc, flush=True)
                r.raise_for_status()
                typ = r.headers.get("Content-Type","").lower()
                if "text/html" not in typ:
                    with target.open("wb") as f:
                        size=0
                        for chunk in r.iter_content(256*1024):
                            size+=len(chunk)
                            if size>100*1024*1024: raise ValueError("download too large")
                            f.write(chunk)
                    if not zipfile.is_zipfile(target): raise ValueError("not an APK zip")
                    return
                html=BeautifulSoup(r.text,"html.parser")
                if html.find(id="challenge-form") or "Just a moment" in (html.title.get_text() if html.title else ""):
                    raise ValueError("site challenge")
                links=html.select("a.downloadButton[href], a#download_link[href], a[data-google-interstitial][href]")
                links += [a for a in html.find_all("a",href=True) if a.get_text(strip=True).lower() in ("click here","here") and "download" in a["href"]]
                href=next((a["href"] for a in links if a["href"] and ("download" in a["href"] or a["href"].endswith(".apk"))),None)
                if not href: raise ValueError("ordinary download link unavailable")
                new=urljoin(r.url,href)
                if urlparse(new).scheme!="https": raise ValueError("non-HTTPS link")
                if new==url: raise ValueError("download loop")
                url=new
        raise ValueError("download did not reach APK")

def analyze(version, slug):
    url=slug if slug.startswith("https://") else BASE+slug
    result={"candidate":version,"source":url,"status":"FAILED"}
    try:
        with tempfile.TemporaryDirectory(prefix="samsung-call-") as td:
            apk=Path(td)/"input.apk"
            fetch(url,apk)
            result["sha256"]=hashlib.sha256(apk.read_bytes()).hexdigest()
            result["bytes"]=apk.stat().st_size
            badging=cmd(AAPT,"dump","badging",apk)
            package=next(x for x in badging.splitlines() if x.startswith("package:"))
            if "name='com.samsung.android.incallui'" not in package or (not version.startswith("firmware-") and "versionName='"+version+"'" not in package):
                raise ValueError("package/version mismatch")
            sig=cmd(SIGN,"verify","--print-certs",apk)
            if CERT not in sig.lower(): raise ValueError("certificate not in pinned allowlist")
            result["package"]=package
            if version=="firmware-A536BXXU4BVJG-oneui50000":
                result["one_ui_property"]=50000
                result["firmware_provenance"]="https://github.com/SelynCatto/samsung_a53x_dump/blob/36de1bc4f9a9b3646809805b9feaf2f4396177e5/system/system/build.prop"
            if version in FIRMWARE_PROPS:
                result["one_ui_property"],result["firmware_provenance"]=FIRMWARE_PROPS[version]
            result["version"]=re.search(r"versionName='([^']+)'",package).group(1)
            result["signature_verified"]=True
            resources=cmd(AAPT,"dump","resources",apk)
            idmap={}
            for line in resources.splitlines():
                m=re.search(r"resource (0x[0-9a-fA-F]+) (?:[^ :]+:)?id/([^ :]+)",line)
                if m: idmap[m.group(1).lower()]=m.group(2)
            if not idmap: raise ValueError("resource table parse empty")
            result["known_ids"]={n:n in idmap.values() for n in KNOWN}
            result["candidate_ids"]=sorted(n for n in set(idmap.values()) if MATCH.search(n))
            # Include even renamed ZIP paths: aapt2 resource table resolves layout names.
            layout_paths={}
            current=None
            for line in resources.splitlines():
                m=re.search(r"resource 0x[0-9a-fA-F]+ (?:[^ :]+:)?layout/([^ :]+)",line)
                if m: current=m.group(1)
                elif re.search(r"resource 0x",line): current=None
                if current:
                    m=re.search(r"(res/[^\s)]+\.xml)",line)
                    if m: layout_paths[m.group(1)]=current
            with zipfile.ZipFile(apk) as z:
                for n in z.namelist():
                    if n.startswith("res/layout") and n.endswith(".xml"):
                        layout_paths.setdefault(n,n)
            result["layout_total"]=len(layout_paths)
            result["layouts"]={}
            result["xml_errors"]=[]
            for path,name in layout_paths.items():
                try:
                    tree=cmd(AAPT,"dump","xmltree","--file",path,apk)
                    ids=sorted({idmap[x.lower()] for x in re.findall(r"0x[0-9a-fA-F]{8}",tree) if x.lower() in idmap and MATCH.search(idmap[x.lower()])})
                    if ids or MATCH.search(name):
                        all_ids=sorted({idmap[x.lower()] for x in re.findall(r"0x[0-9a-fA-F]{8}",tree) if x.lower() in idmap})
                        result["layouts"][path]={"name":name,"ids":all_ids if MATCH.search(name) else ids}
                        if re.search(r"screen_call|text_call|assist_button|popup_view_answer|mini_popup_button",name,re.I):
                            result["layouts"][path]["xml_tree"]=tree
                except Exception as e:
                    result["xml_errors"].append(path)
            result["status"]="STATIC_XML_EXTRACTED" if layout_paths and len(result["xml_errors"])<len(layout_paths) else "RESOURCE_TABLE_ONLY"
    except Exception as e:
        result["error"]=str(e)[:350]
    (OUT/(version+".json")).write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding="utf-8")
    print("RESULT",version,result["status"],"known",result.get("known_ids"),"layouts",result.get("layout_total"),"error",result.get("error"),flush=True)
    return result

if __name__=="__main__":
    with cf.ThreadPoolExecutor(max_workers=4) as pool:
        results=list(pool.map(lambda pair:analyze(*pair),[(k,v) for k,v in CANDIDATES.items() if k in os.environ.get("SCAN_KEYS",",".join(FIRMWARE_PROPS)).split(",")]))
    (OUT/"summary.json").write_text(json.dumps([{k:v for k,v in x.items() if k not in ("layouts","candidate_ids","xml_errors")} for x in results],indent=2))
    if any(x["status"]!="STATIC_XML_EXTRACTED" for x in results):
        raise SystemExit("Incomplete static analysis; do not activate unverified profiles")
