"""Extend the existing UI test without changing original rendering engines."""
from pathlib import Path
import sys
base=Path(sys.argv[1])
p=base/"smoke.py"
s=p.read_text()
i=s.index('        else:raise ValueError(case)')
new=r'''        elif case in ("highlight","annotation"):
            def long_press(n):
                a,b,c,d=map(int,re.findall(r"\d+",n.attrib["bounds"]))
                x=a+min(80,(c-a)//2)
                y=(b+d)//2
                adb("shell","input","swipe",str(x),str(y),str(x),str(y),"1100")
            target=wait(lambda:next((n for n in dump().iter("node") if n.get("text","")=="EPUB FIRST CHAPTER MARKER"),None),"selectable chapter text")
            long_press(target)
            time.sleep(1)
            snap("selected-text")
            label="Highlight" if case=="highlight" else "Note"
            item=action("highlight" if case=="highlight" else "note",label)
            if item is None:
                more=action("overflow","More options")
                if more is not None:click(more)
                item=wait(lambda:action("highlight" if case=="highlight" else "note",label),"original selection menu")
            click(item)
            if case=="highlight":
                click(wait(lambda:node(dump(),"yellow"),"original highlight color picker"))
            else:
                edit=wait(lambda:next((n for n in dump().iter("node") if n.get("class")=="android.widget.EditText" and n.get("resource-id","").endswith("/note")),None),"note editor")
                click(edit)
                adb("shell","input","text","HITEL%sNOTE%sTEST")
                click(wait(lambda:node(dump(),"positive"),"save original note"))
            time.sleep(2)
            toc()
            click(wait(lambda:by_text("Highlights"),"original highlights tab"))
            mark=wait(lambda:node(dump(),"highlight_text"),"saved highlight row")
            assert mark.get("text","").strip(), "Empty saved highlight"
            if case=="annotation":
                note=wait(lambda:node(dump(),"annotation"),"saved annotation")
                assert note.get("text")=="HITEL NOTE TEST",note.attrib
            snap(case+"-saved")
            (root/(case+"-saved.xml")).write_text((root/"last-ui.xml").read_text())
            click(mark)
            wait(lambda:marker("EPUB FIRST CHAPTER MARKER"),"return to saved text")
            print("EPUB_"+case.upper()+"_SAVE_AND_REOPEN_PASS",flush=True)
        elif case=="tts":
            click(toolbar("tts","Read Aloud"))
            def playing():
                return by_text("Pause")
            pause=wait(playing,"original TTS playing control",90)
            snap("tts-playing")
            media=adb("shell","dumpsys","media_session")
            (root/"tts-media-playing.txt").write_text(media)
            assert "org.readium.r2reader" in media,"No app media session"
            click(pause)
            play=wait(lambda:by_text("Play"),"TTS pause control",45)
            snap("tts-paused")
            click(play)
            wait(playing,"TTS resume control",45)
            click(wait(lambda:by_text("Stop"),"original TTS stop control"))
            wait(lambda:by_text("Stop") is None,"TTS controls closed",45)
            print("EPUB_TTS_CONTROL_SESSION_PASS",flush=True)
'''
s=s[:i]+new+s[i:]
p.write_text(s)
# Longer reading passage keeps the TTS session alive during UI hierarchy inspection.
f=base/"fixtures.py";t=f.read_text()
t=t.replace("This original synthetic text is a reader validation fixture.", "This original synthetic text is a reader validation fixture. "+("The reader speaks this original sentence aloud to validate the speech session. "*60))
f.write_text(t)
