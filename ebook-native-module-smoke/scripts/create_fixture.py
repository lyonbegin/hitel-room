from pathlib import Path
out = Path("app/src/main/assets/fixture.pdf")
out.parent.mkdir(parents=True, exist_ok=True)
objs = [b"<< /Type /Catalog /Pages 2 0 R >>",
b"<< /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >>",
b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] /Resources << /Font << /F1 5 0 R >> >> /Contents 6 0 R >>",
b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] /Resources << /Font << /F1 5 0 R >> >> /Contents 7 0 R >>",
b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"]
for page in [1, 2]:
    stream = f"BT /F1 20 Tf 35 350 Td (Native PDF page {page}) Tj ET".encode()
    objs.append(b"<< /Length " + str(len(stream)).encode() + b" >>\nstream\n" + stream + b"\nendstream")
data = bytearray(b"%PDF-1.4\n")
offsets = [0]
for i, obj in enumerate(objs, 1):
    offsets.append(len(data))
    data.extend(f"{i} 0 obj\n".encode() + obj + b"\nendobj\n")
xref = len(data)
data.extend(f"xref\n0 {len(offsets)}\n0000000000 65535 f \n".encode())
for offset in offsets[1:]:
    data.extend(f"{offset:010d} 00000 n \n".encode())
data.extend(f"trailer\n<< /Size {len(offsets)} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode())
out.write_bytes(data)
