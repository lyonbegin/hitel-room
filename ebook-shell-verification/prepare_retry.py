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
            # Audio playback is verified against the original fragment callback, not a possibly missing UI hierarchy.
            # Logcat was cleared immediately before opening this book and the engine type was already checked.
            def callback_positions():
                log=adb("logcat","-d","-s","AudioReaderFragment:V")
                (root/"audio-playback-callbacks.txt").write_text(log)
                samples=[]
                for line in log.splitlines():
                    match=re.search(r"onPlaybackChanged Playback\\(state=Ready, playWhenReady=true, index=(\\d+), offset=([^,]+),",line)
                    if not match:continue
                    duration=match.group(2)
                    parts=re.findall(r"(\\d+(?:\\.\\d+)?)(ms|h|m|s)\\b",duration)
                    if not parts:continue
                    seconds=sum(float(value)*{"h":3600,"m":60,"s":1,"ms":.001}[unit] for value,unit in parts)
                    samples.append((int(match.group(1)),seconds))
                return samples
            def progressing():
                samples=callback_positions()
                if len(samples)<2:return None
                last=samples[-1]
                if any(index==last[0] and last[1]-offset>=2.0 for index,offset in samples[:-1]):
                    return last
                return None
            try:
                pos=wait(progressing,"original audio callback shows advancing playback",35)
            except RuntimeError:
                button=wait(lambda:next(iter(nodes(dump(),"playPause")),None),"original audio play control",30)
                click(button)
                pos=wait(progressing,"audio advances after play",45)
            assert foreground("ReaderActivity"),"audio reader left foreground"
            print("AUDIO_CALLBACK_PLAYBACK_ADVANCE_PASS",pos,flush=True)
            try:
                dump()
                (root/"audio-ui-initial.xml").write_text((root/"last-ui.xml").read_text())
            except (sp.SubprocessError,ET.ParseError) as exc:
                print("AUDIO_UI_INSPECTION_WARNING",repr(exc),flush=True)
            snap("audio-playing")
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
