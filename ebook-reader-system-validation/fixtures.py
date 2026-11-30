from pathlib import Path
from zipfile import ZipFile, ZIP_STORED, ZIP_DEFLATED
import subprocess
from PIL import Image, ImageDraw
root = Path("fixtures")
root.mkdir(exist_ok=True)
for name, color in [("red", (210, 35, 35)), ("blue", (35, 35, 210))]:
    im = Image.new("RGB", (700, 1000), color)
    draw = ImageDraw.Draw(im)
    draw.rectangle((80, 80, 620, 160), fill=(255,255,255))
    draw.text((100, 105), f"COMIC FIXTURE {name}", fill=(0,0,0))
    im.save(root / f"{name}.png")
with ZipFile(root / "sample.cbz", "w", ZIP_DEFLATED) as z:
    z.write(root / "red.png", "001.png")
    z.write(root / "blue.png", "002.png")
with ZipFile(root / "sample.epub", "w") as z:
    z.writestr("mimetype", "application/epub+zip", compress_type=ZIP_STORED)
    z.writestr("META-INF/container.xml", '<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/book.opf" media-type="application/oebps-package+xml"/></rootfiles></container>')
    z.writestr("OEBPS/book.opf", '''<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="id">urn:uuid:36d36eb9-488a-4f72-a8ed-1d1ccbf98501</dc:identifier><dc:title>Native EPUB Fixture</dc:title><dc:language>en</dc:language><meta property="dcterms:modified">2025-01-01T00:00:00Z</meta></metadata><manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/><item id="one" href="one.xhtml" media-type="application/xhtml+xml"/><item id="two" href="two.xhtml" media-type="application/xhtml+xml"/><item id="cover" href="cover.png" media-type="image/png" properties="cover-image"/></manifest><spine><itemref idref="one"/><itemref idref="two"/></spine></package>''')
    z.writestr("OEBPS/nav.xhtml", '<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>Contents</title></head><body><nav epub:type="toc"><ol><li><a href="one.xhtml">Chapter one</a></li><li><a href="two.xhtml">Chapter two</a></li></ol></nav></body></html>')
    for file, marker in [("one", "EPUB FIRST CHAPTER MARKER"), ("two", "EPUB SECOND CHAPTER MARKER")]:
        z.writestr(f"OEBPS/{file}.xhtml", f'<html xmlns="http://www.w3.org/1999/xhtml"><head><title>{marker}</title></head><body><h1>{marker}</h1><p>This original synthetic text is a reader validation fixture.</p></body></html>')
    z.write(root / "red.png", "OEBPS/cover.png")
for i, freq in [(1,440), (2,660)]:
    subprocess.run(["ffmpeg","-hide_banner","-loglevel","error","-y","-f","lavfi","-i",f"sine=frequency={freq}:duration=45","-metadata",f"title=Chapter {i}","-metadata","album=Native Audio Fixture","-c:a","libmp3lame",str(root / f"chapter{i}.mp3")],check=True)
with ZipFile(root / "sample.zab", "w", ZIP_STORED) as z:
    for i in [1,2]:
        z.write(root / f"chapter{i}.mp3",f"chapter{i}.mp3")
