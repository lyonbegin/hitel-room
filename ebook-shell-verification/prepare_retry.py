from pathlib import Path
import sys
s=Path(sys.argv[1]).read_text()
# Record failures separately; library persistence is independent of playback.
s=s.replace("seen=set()","seen=set()\nfailures=[]")
start=s.index('        if ext=="epub":')
end=s.index('        snap("reader-"+ext)',start)
block=s[start:end]
# Preserve original visual checks; audio requires actual advancing playback, not just an engine log.
a=block.index("        else:\n")
block=block[:a]+'''        else:
            dismiss()
            (root/"audio-ui-initial.xml").write_text((root/"last-ui.xml").read_text())
            snap("audio-initial")
            def control():
                return next(iter(nodes(dump(),"playPause")),None)
            button=wait(control,"original audio play control",45)
            def current_position():
                v=audio_pos()
                if v is not None:return v
                return None
            p0=wait(current_position,"audio timeline initialized",45)
            def advancing():
                p=current_position()
                return p if p is not None and p>p0 else None
            try:wait(advancing,"audio advances",12)
            except RuntimeError:
                click(button)
                wait(advancing,"audio advances after play",45)
            (root/"audio-media-session.txt").write_text(adb("shell","dumpsys","media_session"))
'''
# On any renderer check failure, capture UI and logs but continue to restart check.
s=s[:start]+'        try:\n'+''.join('    '+line+'\n' for line in block.splitlines())+'''            print("SHELF_ENGINE_OPEN_PASS",ext,engine,title,flush=True)
        except Exception as exc:
            failures.append((ext,str(exc)))
            print("SHELF_ENGINE_OPEN_FAIL",ext,repr(exc),flush=True)
            (root/("failure-"+ext+".txt")).write_text(adb("logcat","-d"))
            (root/("media-"+ext+".txt")).write_text(adb("shell","dumpsys","media_session"))
            try:dump()
            except Exception:pass
            if (root/"last-ui.xml").exists():
                (root/("failure-"+ext+".xml")).write_text((root/"last-ui.xml").read_text())
'''+s[end:]
s=s.replace('        print("SHELF_ENGINE_OPEN_PASS",ext,engine,title,flush=True)\n        adb','        adb')
s=s.replace('    print("SHARED_BOOKSHELF_FOUR_ENGINES_PERSISTENCE_PASS",flush=True)','    print("SHARED_BOOKSHELF_FOUR_BOOKS_PERSISTENCE_PASS",flush=True)\n    assert not failures, failures\n    print("SHARED_BOOKSHELF_FOUR_ENGINES_PERSISTENCE_PASS",flush=True)')
Path(sys.argv[2]).write_text(s)
