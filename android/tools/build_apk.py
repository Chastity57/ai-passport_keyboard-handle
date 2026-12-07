"""Dependency-free debug APK build: Python 3, JDK 17, Android SDK 35 / build-tools 35.0.0.
Set JAVA_HOME and ANDROID_SDK_ROOT. Signing key is generated in .local/ and must
never be published; this is a debug key for local installation, not a release key.
"""
from pathlib import Path
import os,subprocess,zipfile
root=Path(__file__).resolve().parents[1]
sdk=Path(os.environ['ANDROID_SDK_ROOT']);jdk=Path(os.environ['JAVA_HOME'])/'bin'
bt=sdk/'build-tools'/'35.0.0';android=sdk/'platforms'/'android-35'/'android.jar'
out=root/'build'/'manual';out.mkdir(parents=True,exist_ok=True)
classes=out/'classes';classes.mkdir(exist_ok=True);dex=out/'dex';dex.mkdir(exist_ok=True)
exe='.exe' if os.name=='nt' else ''
def run(*args):
 args=[str(a) for a in args];print('Running',Path(args[0]).name,flush=True)
 subprocess.run(args,check=True)
src=root/'app'/'src'/'main'
manifest=out/'AndroidManifest.xml'
manifest.write_text((src/'AndroidManifest.xml').read_text(encoding='utf-8').replace('<manifest ', '<manifest package="cn.passport.control" ',1),encoding='utf-8')
run(bt/('aapt2'+exe),'compile','--dir',src/'res','-o',out/'resources.zip')
run(bt/('aapt2'+exe),'link','-I',android,'--manifest',manifest,'-A',src/'assets','--min-sdk-version','26','--target-sdk-version','35','--version-code','2','--version-name','1.1.0','-o',out/'base.apk',out/'resources.zip')
files=list((src/'java').rglob('*.java'))
run(jdk/('javac'+exe),'-encoding','UTF-8','-source','17','-target','17','-classpath',android,'-d',classes,*files)
run(jdk/('java'+exe),'-cp',bt/'lib'/'d8.jar','com.android.tools.r8.D8','--lib',android,'--min-api','26','--output',dex,*classes.rglob('*.class'))
with zipfile.ZipFile(out/'base.apk','a',zipfile.ZIP_DEFLATED) as z:z.write(dex/'classes.dex','classes.dex')
run(bt/('zipalign'+exe),'-f','4',out/'base.apk',out/'aligned.apk')
key=root/'.local'/'debug.keystore';key.parent.mkdir(exist_ok=True)
if not key.exists():run(jdk/('keytool'+exe),'-genkeypair','-keystore',key,'-storepass','android','-keypass','android','-alias','androiddebugkey','-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=Android Debug,O=Android,C=US')
target=root/'dist'/'Passport-Control-1.1.0-debug.apk';target.parent.mkdir(exist_ok=True)
run(jdk/('java'+exe),'-jar',bt/'lib'/'apksigner.jar','sign','--ks',key,'--ks-pass','pass:android','--key-pass','pass:android','--out',target,out/'aligned.apk')
run(jdk/('java'+exe),'-jar',bt/'lib'/'apksigner.jar','verify','--verbose',target)
print('APK:',target)
