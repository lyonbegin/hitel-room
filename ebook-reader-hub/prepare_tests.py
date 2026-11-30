from pathlib import Path
import sys
p=Path(sys.argv[1])
f=p/"fixtures.py"
s=f.read_text().replace("duration=45","duration=180")
assert "duration=180" in s
f.write_text(s)
# Reuse original two-page PDF fixture generator with a colored fixture for visual validation.
s=f.read_text()+'''
def colored_pdf():
    objs=[b"<< /Type /Catalog /Pages 2 0 R >>",b"<< /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >>",
    b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] /Contents 5 0 R >>",
    b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] /Contents 6 0 R >>"]
    for c in [b"0.82 0.1 0.1", b"0.1 0.1 0.82"]:
        stream=c+b" rg 0 0 300 400 re f"
        objs.append(b"<< /Length "+str(len(stream)).encode()+b" >>\\nstream\\n"+stream+b"\\nendstream")
    data=bytearray(b"%PDF-1.4\\n")
    offsets=[0]
    for i,obj in enumerate(objs,1):
        offsets.append(len(data))
        data.extend(f"{i} 0 obj\\n".encode()+obj+b"\\nendobj\\n")
    xref=len(data)
    data.extend(f"xref\\n0 {len(offsets)}\\n0000000000 65535 f \\n".encode())
    for off in offsets[1:]:data.extend(f"{off:010d} 00000 n \\n".encode())
    data.extend(f"trailer\\n<< /Size {len(offsets)} /Root 1 0 R >>\\nstartxref\\n{xref}\\n%%EOF\\n".encode())
    (root/"sample.pdf").write_bytes(data)
colored_pdf()
'''
f.write_text(s)
f=p/"smoke.py";s=f.read_text()
s=s.replace('"audio":("zab","application/audiobook+zip")','"audio":("zab","application/audiobook+zip"),"pdf":("pdf","application/pdf")')
s=s.replace('    elif mode=="comic":','    elif mode in ("comic","pdf"):')
s=s.replace('for axis in ["horizontal","vertical","horizontal"]:', 'for axis in (["vertical","vertical","horizontal","vertical"] if mode=="pdf" else ["horizontal","horizontal","vertical","horizontal"]):')
s=s.replace('print("COMIC_RENDER_AND_NAVIGATION_PASS",flush=True)','print(mode.upper()+"_RENDER_AND_NAVIGATION_PASS",flush=True)')
s=s.replace('    snap("reader-open")','''    snap("reader-open")
    expected={"epub":"EpubReaderInitData","comic":"ImageReaderInitData","audio":"MediaReaderInitData","pdf":"PdfReaderInitData"}[mode]
    hub=adb("logcat","-d","-s","HITEL_READER_HUB:I")
    (root/"hub.log").write_text(hub)
    assert "OPEN_OK" in hub and "engine="+expected in hub, hub''')
s=s.replace('    adb("install","-r","upstream.apk")','    adb("install","-r","upstream.apk")\n    adb("logcat","-c")')
assert "engine="+"" in s and 'mode in ("comic","pdf")' in s
f.write_text(s)
