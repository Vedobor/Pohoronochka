"""Release-APK navigation/offline smoke test on the project's emulator only."""
import pathlib, subprocess, time, json, re, sys, xml.etree.ElementTree as ET
sys.stdout.reconfigure(encoding="utf-8")
ROOT=pathlib.Path(__file__).resolve().parent.parent
ADB=ROOT/'.tools/platform-tools/platform-tools/adb.exe'
checks=[]
def adb(*args):
    return subprocess.check_output([str(ADB),'-s','emulator-5554',*args],timeout=45)
def nodes():
    for _ in range(8):
        try:
            result=adb('shell','uiautomator','dump','/sdcard/window.xml')
            if b'dumped' not in result: raise RuntimeError('Dump not ready')
            found=list(ET.fromstring(adb('shell','cat','/sdcard/window.xml')).iter('node'))
            if not any(n.attrib.get('text') or n.attrib.get('content-desc') for n in found): raise RuntimeError('Accessibility tree not ready')
            return found
        except Exception: time.sleep(1)
    raise RuntimeError('UI unavailable')
def texts():
    return [n.attrib.get('text','') or n.attrib.get('content-desc','') for n in nodes()]
def tap(label,prefix=False):
    for n in reversed(nodes()):
        a=n.attrib;t=a.get('text','') or a.get('content-desc','')
        if a.get('clickable')=='true' and (t.startswith(label) if prefix else t==label):
            x1,y1,x2,y2=map(int,re.findall(r'\d+',a['bounds']))
            if x2>x1 and y2>y1:
                adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.6);return
    raise AssertionError('Missing control '+label)
def check(value,message):
    assert value,message
    checks.append(message)
try:
    tap('Личный кабинет');tap('Мой боец APK001',True)
    check('APK001' in texts(),'Native upgraded dossier retained')
    adb('shell','input','keyevent','4');time.sleep(.5)
    check(any(t.startswith('Мой боец APK001') for t in texts()),'Android Back returns to cabinet')
    tap('МаркетплейZ');tap('Биржа Регионы',True)
    check(any('Биржа' in t for t in texts()),'Native marketplace opens exchange')
    adb('shell','input','keyevent','4');time.sleep(.5)
    check(any(t.startswith('Хедхантинг Каталог') for t in texts()),'Android Back returns to marketplace')
    tap('Хедхантинг Каталог',True)
    check(any('Хедхантинг' in t for t in texts()),'Native marketplace opens headhunting')
    adb('shell','svc','wifi','disable');adb('shell','svc','data','disable')
    adb('shell','am','force-stop','art.pohoronochka.app')
    adb('shell','am','start','-n','art.pohoronochka.app/.MainActivity');time.sleep(3)
    tap('Личный кабинет')
    check(any(t.startswith('Мой боец APK001') for t in texts()),'Offline cold start preserves cabinet and dossier')
    (ROOT/'artifacts/android-1.5-offline.png').write_bytes(adb('exec-out','screencap','-p'))
finally:
    adb('shell','svc','wifi','enable');adb('shell','svc','data','enable')
export=json.loads((ROOT/'artifacts/android-1.5-export.json').read_text(encoding='utf8'))
check(export['data']['rosstat']['registeredDeaths']==490334 and export['data']['rosstat']['value']==720000,'Native public research fetch returned separate aggregates')
check(export['payments'] and export['tickets'][0]['prize'] is not None,'Native payment and drawn prize survived upgrade')
(ROOT/'artifacts/android-1.5-tests.json').write_text(json.dumps({'checks':checks,'android':'15 / API 35 emulator','physicalDeviceTested':False,'sources':export['data']},ensure_ascii=False,indent=2),encoding='utf8')
print('PASS',len(checks),'Android release checks')
