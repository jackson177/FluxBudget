import subprocess as sp, re, time, pathlib, xml.etree.ElementTree as ET
out=pathlib.Path('screens')
out.mkdir(exist_ok=True)
def adb(*args):
    return sp.check_output(['adb',*map(str,args)],timeout=45)
def shell(*a):return adb('shell',*a)
def nodes():
    shell('uiautomator','dump','/sdcard/ui.xml')
    return list(ET.fromstring(adb('exec-out','cat','/sdcard/ui.xml')).iter())
def find(label):
    for _ in range(3):
        ns=nodes()
        for n in ns:
            if label in [n.get('text'),n.get('content-desc')]:return n
        time.sleep(.5)
    raise AssertionError((label,[n.get('text') for n in ns if n.get('text')]))
def tap(label):
    # Use the explicit accessibility label on the add action.
    try: node=find(label)
    except AssertionError:
        if label not in ("Add entry","New bill"):raise
        shell("input","tap",720,1665)
        time.sleep(.8)
        return
    x,y,a,b=map(int,re.findall(r'\d+',node.get('bounds')))
    shell('input','tap',(x+a)//2,(y+b)//2)
    time.sleep(.8)
def field(label,value):
    tap(label)
    shell('input','text',value)
    time.sleep(.65)
    if b'mInputShown=true' in shell('dumpsys','input_method'):
        shell('input','keyevent',4)
    time.sleep(.65)
def shot(name):
    (out/(name+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def launch():
    shell('am','start','-W','-n','com.flux.budget/.MainActivity')
    time.sleep(2)
shell('wm','size','900x2000')
shell('wm','density','360')
shell('cmd','uimode','night','yes')
adb('install','FluxBudget-1.0.0-debug.apk')
try:
    launch()
    shot('empty')
    tap('Set monthly budget  ›')
    field('Amount in IQD','900000')
    tap('Save budget')
    for category,amount,title in [('Income','1400000','Salary'),('Transport','18000','Taxi'),('Food','12500','Lunch')]:
        tap('Add entry')
        tap(category)
        field('Amount in IQD',amount)
        field('Description (optional)',title)
        tap('Save')
    find('869,500')
    shot('home')
    tap('Bills')
    tap('New bill')
    field('Amount in IQD','45000')
    field('Bill name','Internet')
    tap('Save')
    shot('bills')
    tap('Mark paid')
    find('Paid ✓')
    tap('Insights')
    find('824,500')
    shot('insights')
    shell('am','force-stop','com.flux.budget')
    launch()
    find('824,500')
    tap('Activity')
    find('Internet')
    shot('activity')
finally:
    shot('final')
    (out/'crashes.txt').write_bytes(adb('logcat','-b','crash','-d'))
