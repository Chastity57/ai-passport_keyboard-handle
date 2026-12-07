"""Run standalone SDK gates from an activated ESP-IDF 5.5.3 terminal.
--host-only runs the C and bundled layout/publishing checks without ESP-IDF.
"""
from pathlib import Path
import subprocess,sys,argparse
p=argparse.ArgumentParser();p.add_argument('--host-only',action='store_true');p.add_argument('--build-dir',type=Path);args=p.parse_args()
r=Path(__file__).resolve().parents[1]
def run(*argv):subprocess.run([str(x) for x in argv],cwd=r,check=True)
run('cmake','-S','tests','-B','build-host')
run('cmake','--build','build-host','--config','Debug')
run('ctest','--test-dir','build-host','-C','Debug','--output-on-failure')
run(sys.executable,'tests/test_layouts.py')
if not args.host_only:
 import os
 idf=Path(os.environ['IDF_PATH'])/'tools/idf.py'
 version=subprocess.check_output([sys.executable,str(idf),'--version'],text=True)
 if 'ESP-IDF v5.5.3' not in version:raise SystemExit('ESP-IDF 5.5.3 is required')
 app=r/'examples/observatory';build=args.build_dir or app/'build'
 run(sys.executable,idf,'-C',app,'-B',build,'-D','IDF_TARGET=esp32c3','build')
 run(sys.executable,idf,'-C',app,'-B',build,'merge-bin','-o','Passport-Input-Observatory-full.bin')
 run(sys.executable,'tools/verify_firmware.py',build)
 run(sys.executable,'tools/archive_firmware.py','create',build,'--archive-root',r/'dist/firmware')
 print('PASS: Host tests, firmware build, merged layout verification, matching debug archive. Device tests NOT RUN.')
