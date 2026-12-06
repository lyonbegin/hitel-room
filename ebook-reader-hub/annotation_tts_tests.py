"""Extend the existing UI test without changing original rendering engines."""
from pathlib import Path
import sys
base=Path(sys.argv[1])
p=base/"smoke.py"
s=p.read_text()
s=s.replace("from PIL import Image", "from PIL import Image" + chr(10) + "import pytesseract" + chr(10) + "from pytesseract import Output")
i=s.index('        else:raise ValueError(case)')
new=r'''        elif case in ("highlight","annotation"):
            def long_press_paragraph():
                target=wait(lambda:next((n for n in dump().iter("node") if n.get("class")=="android.widget.TextView" and n.get("text","").startswith("This original synthetic text")),None),"visible selectable paragraph")
                a,b,c,d=map(int,re.findall(r"\d+",target.attrib["bounds"]))
                x=a+int((c-a)*0.48)
                y=b+min(150,max(30,(d-b)//5))
                adb("shell","input","swipe",str(x),str(y),str(x),str(y),"1200")
                time.sleep(1)
                return (x,y)
            def tap_web_selection_action(label):
                image_path=snap("selection-menu-"+case)
                data=pytesseract.image_to_data(Image.open(image_path).convert("RGB"),output_type=Output.DICT,config="--psm 6")
                matches=[]
                for i,word in enumerate(data["text"]):
                    if word.strip().casefold()==label.casefold():
                        try: confidence=float(data["conf"][i])
                        except Exception: confidence=0
                        if confidence>=35:
                            x=data["left"][i]+data["width"][i]//2
                            y=data["top"][i]+data["height"][i]//2
                            matches.append((confidence,x,y))
                (root/("selection-ocr-"+case+".txt")).write_text("\n".join(f"{x} {y} conf={conf}" for conf,x,y in matches))
                if not matches:
                    raise RuntimeError("Visible WebView selection action not found by OCR: "+label)
                _,x,y=max(matches)
                adb("shell","input","tap",str(x),str(y))
                time.sleep(1)
                snap("after-selection-action-"+case)
            long_press_paragraph()
            label="Highlight" if case=="highlight" else "Note"
            tap_web_selection_action(label)
            if case=="highlight":
                color=wait(lambda:node(dump(),"yellow"),"original yellow highlight color control")
                click(color)
            else:
                edit=wait(lambda:next((n for n in dump().iter("node") if n.get("class")=="android.widget.EditText" and n.get("resource-id","").endswith("/note")),None),"original note editor")
                click(edit)
                adb("shell","input","text","HITEL_NOTE_123")
                # Emulator accepts injected text without opening a soft keyboard.
                # Pressing BACK here closes the Note dialog itself, so tap its real Save control.
                filled=wait(lambda:next((n for n in dump().iter("node") if n.get("resource-id","").endswith("/note") and n.get("text")=="HITEL_NOTE_123"),None),"note text entered")
                snap("note-filled")
                click(wait(lambda:node(dump(),"positive"),"save original note"))
                wait(lambda:node(dump(),"positive") is None,"note dialog dismissed",30)
            time.sleep(2)
            toc()
            click(wait(lambda:by_text("Highlights"),"original highlights tab"))
            mark=wait(lambda:node(dump(),"highlight_text"),"saved highlight row")
            assert mark.get("text","").strip(),"Empty saved highlight"
            if case=="annotation":
                note=wait(lambda:node(dump(),"annotation"),"saved annotation")
                assert note.get("text")=="HITEL_NOTE_123",note.attrib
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
