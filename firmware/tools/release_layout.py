"""Create a digest-pinned descriptor and NFC link after uploading a layout.
This tool never publishes or writes a tag. Example:
python tools/release_layout.py examples/layouts/example.keyboard60.json --url https://raw.githubusercontent.com/OWNER/REPO/COMMIT/layout.json --output release/keyboard
Optional: --metadata examples/metadata.json --header examples/metadata.h
"""
import argparse,json,hashlib,urllib.parse
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('layout',type=Path);p.add_argument('--url',required=True);p.add_argument('--output',type=Path,required=True);p.add_argument('--metadata',type=Path);p.add_argument('--header',type=Path);a=p.parse_args()
u=urllib.parse.urlparse(a.url)
if u.scheme!='https' or u.username or u.port or not (u.hostname=='raw.githubusercontent.com' and len(u.path.split('/'))>=5 or u.hostname=='github.com' and '/releases/download/' in u.path):p.error('Expected a public GitHub HTTPS Raw/Release file URL')
b=a.layout.read_bytes();j=json.loads(b)
if len(b)>65536 or j['formatVersion']!=1 or not 0<len(j['controls'])<=96 or j['layoutId'].startswith('builtin.'):p.error('Invalid custom layout')
d={k:j[k] for k in ('appId','layoutId','revision')};d.update(url=a.url,sha256=hashlib.sha256(b).hexdigest())
a.output.mkdir(parents=True,exist_ok=True)
(a.output/'descriptor.json').write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
link='passport://connect?'+urllib.parse.urlencode(d)
(a.output/'nfc-link.txt').write_text(link+'\n',encoding='utf-8')
if a.metadata:
 m=json.loads(a.metadata.read_text(encoding='utf-8'))
 if m['appId']!=d['appId']:p.error('Metadata appId mismatch')
 m['layout']=d;s=json.dumps(m,ensure_ascii=True,separators=(',',':'))
 if len(s.encode())>4096:p.error('Metadata exceeds 4096 bytes; shorten action names')
 a.metadata.write_text(s+'\n',encoding='utf-8')
 if a.header:a.header.write_text('static const char passport_demo_metadata[] = '+json.dumps(s)+';\n',encoding='utf-8')
print(json.dumps(d,ensure_ascii=False,indent=2));print('Use fixed NFC entry passport://connect for NTAG213; the full pinned link may not fit.')
