"""Check bundled layouts and metadata/action consistency with no third-party deps."""
import json,unittest,tempfile,subprocess,sys,hashlib,urllib.parse
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
class BundledLayouts(unittest.TestCase):
 def test_action_contract(self):
  meta=json.loads((ROOT/'examples/metadata.json').read_text(encoding='utf-8'))
  self.assertLessEqual(len(json.dumps(meta,separators=(',',':')).encode()),4096)
  actions={a['id']:a['kind'] for a in meta['actions']}
  self.assertEqual(len(actions),len(meta['actions']))
  for f in (ROOT/'examples/layouts').glob('*.json'):
   b=f.read_bytes();self.assertLessEqual(len(b),65536);l=json.loads(b)
   self.assertEqual(l['formatVersion'],1);self.assertEqual(l['appId'],meta['appId']);self.assertGreater(l['revision'],0)
   ids=set();aids=set()
   for c in l['controls']:
    self.assertNotIn(c['id'],ids);ids.add(c['id']);self.assertNotIn(c['action'],aids);aids.add(c['action'])
    self.assertEqual(c['type'],actions[c['action']]);self.assertGreater(c['w'],0);self.assertGreater(c['h'],0)
    self.assertGreaterEqual(c['x'],0);self.assertGreaterEqual(c['y'],0);self.assertLessEqual(c['x']+c['w'],1.00001);self.assertLessEqual(c['y']+c['h'],1.00001)
 def test_keyboard_inventory(self):
  l=json.loads((ROOT/'examples/layouts/builtin.keyboard60.json').read_text(encoding='utf-8'))
  self.assertEqual(len(l['controls']),60);names={c['label'] for c in l['controls']};self.assertNotIn('RCtrl',names)
  self.assertTrue({'LShift','RShift','Space','Fn','Menu','Esc'}.issubset(names))
  self.assertEqual(next(c['action'] for c in l['controls'] if c['label']=='Space'),66)
 def test_positional_gamepad(self):
  p=json.loads((ROOT/'examples/layouts/builtin.playstation.json').read_text(encoding='utf-8'));x=json.loads((ROOT/'examples/layouts/builtin.xbox.json').read_text(encoding='utf-8'))
  self.assertEqual([c['action'] for c in p['controls']],[c['action'] for c in x['controls']]);self.assertEqual(p['controls'][4]['label'],'×');self.assertEqual(x['controls'][4]['label'],'A')
 def test_publisher_descriptor(self):
  with tempfile.TemporaryDirectory() as tmp:
   tmp=Path(tmp);meta=tmp/'metadata.json';meta.write_bytes((ROOT/'examples/metadata.json').read_bytes());layout=ROOT/'examples/layouts/example.keyboard60.json'
   args=[sys.executable,str(ROOT/'tools/release_layout.py'),str(layout),'--url','https://raw.githubusercontent.com/OWNER/REPO/COMMIT/keyboard.json','--output',str(tmp/'release'),'--metadata',str(meta),'--header',str(tmp/'metadata.h')]
   subprocess.run(args,check=True,capture_output=True)
   desc=json.loads((tmp/'release/descriptor.json').read_text(encoding='utf-8'));self.assertEqual(desc['sha256'],hashlib.sha256(layout.read_bytes()).hexdigest());self.assertEqual(json.loads(meta.read_text())['layout'],desc);self.assertTrue((tmp/'metadata.h').read_text().startswith('static const char'))
   link=(tmp/'release/nfc-link.txt').read_text().strip();self.assertEqual(urllib.parse.parse_qs(urllib.parse.urlparse(link).query)['sha256'][0],desc['sha256'])
   args[4]='https://github.com/OWNER/REPO/blob/main/keyboard.json';self.assertNotEqual(subprocess.run(args,capture_output=True).returncode,0)
if __name__=='__main__':unittest.main()
