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
            if label in [n.get("text","").strip(),n.get("content-desc","")]:return n
        time.sleep(.5)
    raise AssertionError((label,[n.get('text') for n in ns if n.get('text')]))
def tap(label):
    # Use the explicit accessibility label on the add action.
    try: node=find(label)
    except AssertionError:
        if label not in ("Add entry","New bill"):raise
        shell("input","tap",720,1580)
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
    shell('am','start','-W','-n','com.flux.budget.preview/com.flux.budget.MainActivity')
    time.sleep(2)
shell('wm','size','900x2000')
shell('wm','density','360')
shell('cmd','uimode','night','yes')
import sqlite3,tempfile
pkg="com.flux.budget.preview"
adb("install","FluxBudget-1.1.0-debug.apk")
shell("am","force-stop",pkg)
shell("pm","clear",pkg)
def seed(target,data):
    with tempfile.NamedTemporaryFile() as source:
        source.write(data)
        source.flush()
        adb("push",source.name,"/data/local/tmp/budget-fixture")
        shell("cat /data/local/tmp/budget-fixture | run-as "+pkg+" tee "+target+" >/dev/null")
        assert adb("exec-out","run-as",pkg,"cat",target)==data, target
        shell("rm /data/local/tmp/budget-fixture")
month=shell("date","+%Y-%m").decode().strip()
with tempfile.NamedTemporaryFile() as file:
    db=sqlite3.connect(file.name)
    db.executescript("CREATE TABLE entries(id INTEGER PRIMARY KEY,kind TEXT,name TEXT,amount INTEGER,day TEXT,category TEXT,bill INTEGER); CREATE TABLE limits(month TEXT PRIMARY KEY,amount INTEGER);")
    db.execute("INSERT INTO limits VALUES (?,?)",(month,900000))
    for i,(kind,title,amount,category) in enumerate([("Income","Salary",1400000,"Salary"),("Expense","Lunch",12500,"Food"),("Expense","Taxi",18000,"Transport"),("Bill","Internet",45000,"Bills")]):
        db.execute("INSERT INTO entries VALUES (?,?,?,?,?,?,NULL)",(i+1,kind,title,amount,month+"-01",category))
    db.commit()
    db.close()
    shell("run-as",pkg,"mkdir","-p","databases")
    seed("databases/budget.db",pathlib.Path(file.name).read_bytes())
try:
    launch()
    find("869,500")
    shot("home")
    tap("Add entry")
    shot("editor")
    field("Amount in IQD","500")
    tap("Save")
    find("869,000")
    tap("Menu")
    shot("menu")
    tap("Bills")
    shot("bills")
    tap("Mark paid")
    find("Paid ✓")
    tap("Insights")
    shot("insights")
    shell("am","force-stop",pkg)
    launch()
    find("824,000")
    tap("Activity")
    find("Internet")
    shot("activity")
    shell("am","force-stop",pkg)
    shell("run-as",pkg,"mkdir","-p","shared_prefs")
    seed("shared_prefs/appearance.xml",b'<map><boolean name="ar" value="true" /></map>')
    launch()
    shot("arabic")
    find("القائمة")
finally:
    shot("final")
    (out/"crashes.txt").write_bytes(adb("logcat","-b","crash","-d"))
