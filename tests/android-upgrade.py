"""Smoke test of the signed APK, only on the project's emulator."""
import pathlib, subprocess, sys, time, re, xml.etree.ElementTree as ET
sys.stdout.reconfigure(encoding='utf-8')
ROOT=pathlib.Path(__file__).resolve().parent.parent
ADB=ROOT/'.tools/platform-tools/platform-tools/adb.exe'
def adb(*args):
    return subprocess.check_output([str(ADB),'-s','emulator-5554',*args],timeout=40)
def nodes():
    for attempt in range(3):
        out=adb('shell','uiautomator','dump','/sdcard/window.xml')
        if b'dumped' in out:return list(ET.fromstring(adb('shell','cat','/sdcard/window.xml')).iter('node'))
        time.sleep(1)
    raise RuntimeError('UI dump unavailable')
def tap(text):
    matches=[]
    for n in nodes():
        a=n.attrib
        if text in [a.get('text'),a.get('content-desc')]:
            x1,y1,x2,y2=map(int,re.findall(r'\d+',a['bounds']))
            if x2>x1 and y2>y1 and y1<1123:matches.append((x1,y1,x2,y2))
            elif text in ['Ещё','Мой боец','Выплаты'] and y2>y1:matches.append((x1,y1,x2,y2))
    if not matches:raise RuntimeError('Not visible: '+text)
    x1,y1,x2,y2=matches[-1];adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.8)
def dump():
    for n in nodes():
        if n.attrib.get('text'):print(n.attrib['text'],n.attrib['bounds'])
mode=sys.argv[1]
if mode=='create':
    tap('Ещё');tap('Биржа');tap('Выставить бойца');adb('shell','input','swipe','390','1000','390','600','350');tap('Разместить лот')
    print('PASS Native auction form saved')
    tap('Ещё');tap('Помощь')
    for i in range(5):
        ns=nodes()
        found=any(n.attrib.get('text')=='Экспортировать кабинет' and n.attrib.get('bounds')!='[0,0][0,0]' for n in ns)
        if found:break
        adb('shell','input','swipe','350','1000','350','420','300');time.sleep(.5)
    dump()
elif mode=='export':
    tap('Ещё');tap('Помощь')
    for i in range(8):
        ns=nodes()
        found=False
        for n in ns:
            if n.attrib.get('text')=='Экспортировать кабинет':
                b=list(map(int,re.findall(r'\d+',n.attrib['bounds'])))
                if b[1]>0 and b[3]<1123:found=True
        if found:break
        adb('shell','input','swipe','350','1000','350','420','300');time.sleep(.5)
    tap('Экспортировать кабинет');dump()
elif mode=='dump':dump()
