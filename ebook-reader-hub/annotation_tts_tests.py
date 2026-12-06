"""Extend the existing UI test without changing original rendering engines."""
from pathlib import Path
import sys
base=Path(sys.argv[1])
p=base/"smoke.py"
s=p.read_text()
i=s.index('        else:raise ValueError(case)')
new=r'''        elif case in ("highlight","annotation"):
            label="Highlight" if case=="highlight" else "Note"
            key="highlight" if case=="highlight" else "note"
            item=None
            def tap_visual_action(label):
                image=snap("selection-menu-"+case)
                raw=sp.check_output(["tesseract",str(image),"stdout","tsv"],text=True)
                matches=[]
                for line in raw.splitlines()[1:]:
                    parts=line.split("\t")
                    if len(parts)<12 or parts[11].strip().casefold()!=label.casefold():
                        continue
                    try:
                        confidence=float(parts[10])
                        left,top,width,height=map(int,parts[6:10])
                    except (ValueError,IndexError):
                        continue
                    if confidence>=25 and width>0 and height>0:
                        matches.append((confidence,left+width//2,top+height//2))
                if not matches:
                    return False
                confidence,x,y=max(matches)
                print("SELECTION_ACTION_OCR",label,round(confidence,1),x,y,flush=True)
                adb("shell","input","tap",str(x),str(y))
                time.sleep(1)
                return True
            selected_action=False
            for attempt,(fx,fy) in enumerate(((0.35,0.5),(0.65,0.5),(0.5,0.5),(0.25,0.5))):
                if not activity():
                    click(wait(lambda:node(dump(),"bookshelf_cardView"),"reopen reader after selection exit"))
                    wait(activity,"reader reopened")
                    time.sleep(3)
                def text_target():
                    candidates=[]
                    for n in dump().iter("node"):
                        text=n.get("text","")
                        if not text.startswith("This original synthetic text is a reader validation fixture."):
                            continue
                        if n.get("class","")!="android.widget.TextView":
                            continue
                        a,b,c,d=map(int,re.findall(r"\d+",n.attrib["bounds"]))
                        if c>a and d>b:
                            candidates.append(((c-a)*(d-b),n))
                    # Select a real paragraph inside the EPUB WebView, not the
                    # non-selectable heading/accessibility wrapper.
                    return max(candidates,key=lambda v:v[0])[1] if candidates else None
                target=wait(text_target,"actual selectable EPUB paragraph node")
                a,b,c,d=map(int,re.findall(r"\d+",target.attrib["bounds"]))
                x,y=int(a+(c-a)*fx),int(b+(d-b)*fy)
                print("SELECTION_PROBE",attempt,target.attrib["bounds"],x,y,flush=True)
                adb("shell","input","swipe",str(x),str(y),str(x),str(y),"1100")
                time.sleep(2)
                snap("selected-text-"+str(attempt))
                ui=dump()
                (root/("selection-"+str(attempt)+".xml")).write_text((root/"last-ui.xml").read_text())
                print("SELECTION_UI",[(n.get("text"),n.get("content-desc"),n.get("resource-id")) for n in ui.iter("node") if n.get("text") or n.get("content-desc")],flush=True)
                # Readium renders the selection toolbar in its Compose overlay.
                # uiautomator sees the selected WebView text but omits these visible
                # action labels, so use OCR on the real screenshot to tap the label.
                if tap_visual_action(label):
                    selected_action=True
                    break
                item=action(key,label)
                if item is None:
                    more=action("overflow","More options")
                    if more is not None:
                        click(more)
                        time.sleep(1)
                        item=action(key,label)
                if item is not None:
                    click(item)
                    selected_action=True
                    break
            if not selected_action:
                raise RuntimeError("Timeout: visible selection action label "+label)
            if case=="highlight":
                click(wait(lambda:node(dump(),"yellow"),"original highlight color picker"))
            else:
                edit=wait(lambda:next((n for n in dump().iter("node") if n.get("class")=="android.widget.EditText" and n.get("resource-id","").endswith("/note")),None),"note editor")
                click(edit)
                adb("shell","input","text","HITEL_NOTE_TEST")
                # The IME overlays the dialog's Save button. Dismiss the keyboard
                # before tapping Save so the key event is not swallowed by the IME.
                adb("shell","input","keyevent","4")
                time.sleep(1)
                click(wait(lambda:node(dump(),"positive"),"visible Save original note"))
                wait(lambda:node(dump(),"note") is None,"note editor closes after save",30)
            time.sleep(2)
            toc()
            click(wait(lambda:by_text("Highlights"),"original highlights tab"))
            mark=wait(lambda:node(dump(),"highlight_text"),"saved highlight row")
            assert mark.get("text","").strip(), "Empty saved highlight"
            if case=="annotation":
                note=wait(lambda:node(dump(),"annotation"),"saved annotation")
                assert note.get("text")=="HITEL_NOTE_TEST",note.attrib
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
