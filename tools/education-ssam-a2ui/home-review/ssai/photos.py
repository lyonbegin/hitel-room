"""Cache the photo backgrounds alongside SSAI during packaging, never in the client."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from subprocess import run
import sys

images={
    "office": "1497366754035-f200968a6e72",
    "shop": "1441986300917-64674bd600d8",
    "flat": "1600210492486-724fe5c67fb0",
    "clinic": "1519494026892-80bbd2d6fd0d",
    "study": "1523240795612-9a054b0db644",
    "auto": "1492144534655-ae79c964c9d7",
    "travel": "1436491865332-7a61a109cc05",
    "cafe": "1442512595331-e89e73853f31",
    "repair": "1581578731548-c64695cc6952",
    "papers": "1450101499163-c8848c66ca85",
    "product": "1505740420928-5e560c06d30e",
    "walking": "1519608487953-e999c86e7455"
}
dest=Path(sys.argv[1])/'media'
def fetch(item):
    name, photo=item
    url='https://images.unsplash.com/photo-'+photo+'?q=80&w=800'
    p=dest/(name+'.jpg')
    if not p.exists():
        response=run(['curl','-fsSL','--retry','2','--max-time','25',url],capture_output=True)
        if response.returncode or not response.stdout.startswith(b'\xff\xd8'):
            raise ValueError('Unable to retrieve JPEG '+url)
        p.write_bytes(response.stdout)
    return name+' · '+url

with ThreadPoolExecutor(max_workers=5) as pool:
    credits=list(pool.map(fetch,images.items()))
(dest/'home-sources.txt').write_text('Unsplash · https://unsplash.com/license\n'+'\n'.join(credits))
print('SSAI photo backgrounds',len(credits))
