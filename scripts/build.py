"""Build a native Android APK using JDK 17 and Android SDK 36; no Gradle needed."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import xml.etree.ElementTree as ET
import zipfile
from toolchain import ROOT,java_tool

ANDROID='{http://schemas.android.com/apk/res/android}'
def main():
    parser=argparse.ArgumentParser(description=__doc__)
    mode=parser.add_mutually_exclusive_group()
    mode.add_argument('--release',action='store_true',help='Use a private signing key supplied through environment variables')
    mode.add_argument('--debug',action='store_true',help='Create a local development APK (default)')
    parser.add_argument('--jdk',type=Path)
    parser.add_argument('--sdk',type=Path,help='Android SDK root; defaults to ANDROID_SDK_ROOT or ANDROID_HOME')
    parser.add_argument('--android-jar',type=Path,help='Optional explicit SDK 36 android.jar')
    parser.add_argument('--build-tools',type=Path,help='Optional explicit Android build-tools 36.0.0 directory')
    args=parser.parse_args()
    sdk=args.sdk or Path(os.environ.get('ANDROID_SDK_ROOT',os.environ.get('ANDROID_HOME','android-sdk')))
    android_jar=(args.android_jar or sdk/'platforms/android-36/android.jar').resolve()
    build_tools=(args.build_tools or sdk/'build-tools/36.0.0').resolve()
    if not android_jar.is_file() or not build_tools.is_dir():
        parser.error('Install platforms;android-36 and build-tools;36.0.0. Set ANDROID_HOME, --sdk, or the explicit tool paths.')
    environment=os.environ.copy()
    if args.release:
        required=('HELIOVEER_KEYSTORE','HELIOVEER_KEY_ALIAS','HELIOVEER_STORE_PASSWORD')
        if any(not environment.get(key) for key in required):
            parser.error('Release signing requires '+', '.join(required)+'. No release key is generated automatically.')
        keystore=Path(environment['HELIOVEER_KEYSTORE']).expanduser().resolve()
        if not keystore.is_file():parser.error('The private release keystore does not exist.')
        alias=environment['HELIOVEER_KEY_ALIAS']
        environment.setdefault('HELIOVEER_KEY_PASSWORD',environment['HELIOVEER_STORE_PASSWORD'])
    output=(ROOT/'app/build').resolve();output.mkdir(parents=True,exist_ok=True)
    for name in ('classes','generated','dex'):
        target=(output/name).resolve()
        if target.parent!=output:raise SystemExit('Invalid build output path')
        if target.exists():shutil.rmtree(target)
        target.mkdir()
    def run(command,capture=False):
        result=subprocess.run([str(item) for item in command],check=True,env=environment,
            stdout=subprocess.PIPE if capture else None,stderr=subprocess.STDOUT if capture else None)
        return result.stdout.decode('utf-8',errors='replace') if capture else ''
    def tool(name):return build_tools/(name+('.exe' if os.name=='nt' else ''))
    java=java_tool('java',args.jdk)
    aapt=tool('aapt2')
    manifest_tree=ET.parse(ROOT/'app/AndroidManifest.xml');manifest=manifest_tree.getroot()
    if args.release and manifest.attrib.get('package')!='it.helioveer.app':
        raise SystemExit('Official releases must use the HelioVeer application ID: it.helioveer.app')
    version=manifest.attrib[ANDROID+'versionName']
    app=manifest.find('application');app.set(ANDROID+'debuggable','false' if args.release else 'true')
    ET.register_namespace('android',ANDROID[1:-1])
    generated_manifest=output/'AndroidManifest.xml';manifest_tree.write(generated_manifest,encoding='utf-8',xml_declaration=True)
    resources=output/'compiled-res.zip'
    # aapt2 creates this archive; remove only the known output file before rebuilding.
    if resources.exists():resources.unlink()
    run([aapt,'compile','--dir',ROOT/'app/res','-o',resources])
    run([aapt,'link','-o',output/'resources.apk','-I',android_jar,'--manifest',generated_manifest,'--java',output/'generated',resources])
    sources=sorted((ROOT/'app/src').rglob('*.java'))+sorted((output/'generated').rglob('*.java'))
    boot=os.pathsep.join((str(android_jar),str(build_tools/'core-lambda-stubs.jar')))
    run([java_tool('javac',args.jdk),'-encoding','UTF-8','-source','8','-target','8','-bootclasspath',boot,'-d',output/'classes',*sources])
    run([java,'-cp',build_tools/'lib/d8.jar','com.android.tools.r8.D8','--min-api','28','--lib',android_jar,'--output',output/'dex',*sorted((output/'classes').rglob('*.class'))])
    unsigned=output/'unsigned.apk';shutil.copyfile(output/'resources.apk',unsigned)
    with zipfile.ZipFile(unsigned,'a',compression=zipfile.ZIP_DEFLATED) as archive:archive.write(output/'dex/classes.dex','classes.dex')
    aligned=output/'aligned.apk';run([tool('zipalign'),'-f','-p','4',unsigned,aligned])
    if not args.release:
        keystore=output/'debug.keystore';alias='androiddebugkey'
        environment['HELIOVEER_STORE_PASSWORD']='android'
        environment['HELIOVEER_KEY_PASSWORD']='android'
        if not keystore.exists():
            run([java_tool('keytool',args.jdk),'-genkeypair','-keystore',keystore,'-storepass:env','HELIOVEER_STORE_PASSWORD','-keypass:env','HELIOVEER_KEY_PASSWORD','-alias',alias,'-dname','CN=Android Debug,O=Android,C=US','-keyalg','RSA','-keysize','2048','-validity','10000'])
    apk=output/('HelioVeer-'+version+('' if args.release else '-debug')+'.apk')
    signer=[java,'-jar',build_tools/'lib/apksigner.jar']
    run([*signer,'sign','--ks',keystore,'--ks-key-alias',alias,'--ks-pass','env:HELIOVEER_STORE_PASSWORD','--key-pass','env:HELIOVEER_KEY_PASSWORD','--v4-signing-enabled','false','--out',apk,aligned])
    verification=run([*signer,'verify','--verbose','--print-certs',apk],capture=True)
    (output/'signature-verification.txt').write_text(verification,encoding='utf-8')
    badging=run([aapt,'dump','badging',apk],capture=True)
    if args.release and 'application-debuggable' in badging:raise SystemExit('Release APK unexpectedly enables debugging')
    dex=(output/'dex/classes.dex').read_bytes()
    if b'LabControlReceiver' in dex or b'DeviceChecks' in dex:raise SystemExit('Local laboratory components found in APK')
    digest=hashlib.sha256(apk.read_bytes()).hexdigest()
    (output/'SHA256SUMS').write_text(digest+'  '+apk.name+'\n',encoding='ascii')
    summary={'version':version,'versionCode':int(manifest.attrib[ANDROID+'versionCode']),'release':args.release,'debuggable':not args.release,'apk':apk.name,'sha256':digest,'signatureVerified':True,'laboratoryComponents':False}
    (output/'verification.json').write_text(json.dumps(summary,indent=2),encoding='utf-8')
    print(json.dumps(summary,indent=2))

if __name__=='__main__':main()
