"""Extended tests against the same SHA-verified integrated APK, no engine modifications."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/"smoke.py"
s=p.read_text()
start=s.index("def dump():")
end=s.index("def node(",start)
s=s[:start]+'''def dump():
    for attempt in range(4):
        try:
            adb("shell","rm","-f","/sdcard/window.xml")
            adb("shell","uiautomator","dump","/sdcard/window.xml",timeout=20)
            data=adb("shell","cat","/sdcard/window.xml",timeout=20)
            tree=ET.fromstring(data)
            (root/"last-ui.xml").write_text(data)
            return tree
        except (sp.CalledProcessError, sp.TimeoutExpired, ET.ParseError) as error:
            print(f"UI_DUMP_RETRY {attempt+1}: {error}",flush=True)
            time.sleep(2)
    raise RuntimeError("fresh hierarchy unavailable")
'''+s[end:]
start=s.index('    if mode=="epub":')
end=s.index('    elif mode in ("comic","pdf"):',start)
s=s[:start]+'''    if mode=="epub":
        case=__import__("os").environ.get("EPUB_CASE","navigation")
        def by_text(value):
            return next((n for n in dump().iter("node") if value in (n.get("text",""), n.get("content-desc",""))),None)
        def action(rid,desc):
            tree=dump()
            return node(tree,rid) if node(tree,rid) is not None else next((n for n in tree.iter("node") if n.get("content-desc")==desc or n.get("text")==desc),None)
        def toolbar(rid,desc):
            n=action(rid,desc)
            if n is not None:return n
            size=adb("shell","wm","size")
            w,h=map(int,re.findall(r"(\\d+)x(\\d+)",size)[-1])
            adb("shell","input","tap",str(w//2),str(h//2))
            time.sleep(1)
            return wait(lambda:action(rid,desc),"toolbar "+desc)
        def toc():
            click(toolbar("toc","Book navigation menu"))
            wait(lambda:by_text("Contents"),"original contents tab")
        def chapter_two():
            toc()
            click(wait(lambda:by_text("Chapter two"),"second chapter in original TOC"))
            wait(lambda:marker("EPUB SECOND CHAPTER MARKER"),"second chapter body",90)
        wait(lambda:marker("EPUB FIRST CHAPTER MARKER"),"first chapter rendered",90)
        snap("chapter-one")
        (root/"chapter-one.xml").write_text((root/"last-ui.xml").read_text())
        if case=="navigation":
            chapter_two()
            snap("chapter-two")
            (root/"chapter-two.xml").write_text((root/"last-ui.xml").read_text())
            print("EPUB_TOC_NAVIGATION_PASS",flush=True)
        elif case=="search":
            click(toolbar("search","Search"))
            field=wait(lambda:node(dump(),"search_src_text"),"original search text field")
            click(field)
            adb("shell","input","text","SECOND%sCHAPTER%sMARKER")
            adb("shell","input","keyevent","66")
            result=wait(lambda:next((n for n in dump().iter("node") if "SECOND CHAPTER MARKER" in n.get("text","").upper() and not n.get("resource-id","").endswith("/search_src_text")),None),"actual search result",90)
            snap("search-result")
            (root/"search-result.xml").write_text((root/"last-ui.xml").read_text())
            click(result)
            wait(lambda:marker("EPUB SECOND CHAPTER MARKER"),"search result navigation",90)
            snap("search-target")
            print("EPUB_SEARCH_AND_NAVIGATION_PASS",flush=True)
        elif case=="bookmark":
            click(toolbar("bookmark","Add a bookmark"))
            time.sleep(2)
            toc()
            click(wait(lambda:by_text("Bookmarks"),"original bookmark tab"))
            mark=wait(lambda:node(dump(),"bookmark_chapter"),"saved bookmark row")
            snap("bookmark-list")
            (root/"bookmark-list.xml").write_text((root/"last-ui.xml").read_text())
            click(mark)
            wait(lambda:marker("EPUB FIRST CHAPTER MARKER"),"return to bookmarked content",90)
            print("EPUB_BOOKMARK_SAVE_AND_REOPEN_PASS",flush=True)
        else:raise ValueError(case)
'''+s[end:]
s=s.replace('    time.sleep(2)\n    dismiss_immersive()\n    snap("reader-open")','    time.sleep(5)\n    dismiss_immersive()\n    snap("reader-open")')
p.write_text(s)
