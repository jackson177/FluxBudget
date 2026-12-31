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
import sqlite3,tempfile,json
pkg="com.flux.budget.preview"
adb("install","FluxBudget-1.2.3-debug.apk")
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
    # A real format-2 ledger from the signed predecessor, with two wallets and a manual plan.
    shell("am","force-stop",pkg)
    day=shell("date","+%F").decode().strip()
    legacy={"format":2,"wallets":[{"id":1,"name":"Cash","opening":100000},{"id":2,"name":"Bank","opening":40000}],
        "custom":[],"items":[{"id":22,"type":"Goal","title":"Trip","amount":60000,"date":day,"category":"Other","progress":10000},
        {"id":23,"type":"Owed","title":"Loan","amount":30000,"date":day,"category":"Other","progress":5000}],
        "limits":{month:120000}}
    seed("files/ledger-v2.json",json.dumps(legacy).encode())
    launch()
    tap("Activity")
    tap("Transfer between wallets")
    shot("transfer")
    field("Amount in IQD","20000")
    tap("Save movement")
    find("Wallet transfer")
    def ledger():
        return json.loads(adb("exec-out","run-as",pkg,"cat","files/ledger-v2.json"))
    current=ledger()
    assert current["format"]==3
    transfer=next(it for it in current["items"] if it["type"]=="Transfer")
    assert (transfer["wallet"],transfer["destination"],transfer["amount"])==(1,2,20000)
    tap("Menu")
    tap("Savings goals")
    tap("Record movement")
    field("Amount in IQD","7000")
    tap("Save movement")
    assert any(it["type"]=="Saved" and it["tracker"]==22 and it["amount"]==7000 for it in ledger()["items"])
    shot("savings")
    tap("Back")
    tap("Debts")
    tap("Record movement")
    field("Amount in IQD","2500")
    tap("Save movement")
    saved=ledger()
    assert any(it["type"]=="Repaid" and it["tracker"]==23 and it["amount"]==2500 for it in saved["items"])
    assert next(it for it in saved["items"] if it["id"]==22)["progress"]==10000
    shell("am","force-stop",pkg)
    launch()
    assert ledger()==saved
    find("Safe to spend")
    shot("forecast")
    # Match the other Flux apps' Android wallpaper palette, including separate OLED mode.
    import struct
    shell("run-as",pkg,"mkdir","-p","shared_prefs")
    def theme_mode(mode,dynamic):
        shell("am","force-stop",pkg)
        seed("shared_prefs/appearance.xml",f'<map><int name="theme" value="{mode}" /><boolean name="dynamic" value="{str(dynamic).lower()}" /><boolean name="ar" value="false" /></map>'.encode())
        launch()
        find("Safe to spend")
    def screen_color():
        raw=adb("exec-out","screencap")
        w,h,fmt=struct.unpack_from("<III",raw)
        assert fmt in (1,2), (w,h,fmt)
        start=len(raw)-w*h*4
        assert start in (12,16), (w,h,fmt,start)
        i=start+((h//4)*w+3)*4
        return raw[i:i+3].hex()
    def sys_color(name):
        value=shell("cmd","overlay","lookup","android","android:color/"+name).decode().strip()
        colors=re.findall(r'#[0-9a-fA-F]{8}',value)
        assert colors,value
        return colors[-1][-6:].lower()
    def blend(base,accent,p):
        return "".join(f"{int(int(base[i:i+2],16)*(1-p)+int(accent[i:i+2],16)*p+.5):02x}" for i in (0,2,4))
    def verify_pill(slot):
        # At the emulator's 360 dpi, Flux Weather's 64 x 32 dp pill is 144 x 72 px.
        raw=adb("exec-out","screencap")
        w,h,fmt=struct.unpack_from("<III",raw)
        assert fmt in (1,2)
        start=len(raw)-w*h*4
        assert start in (12,16)
        target=bytes.fromhex(sys_color("system_secondary_container_dark"))
        left,right=slot*w//4,(slot+1)*w//4
        # Locate both dock edges by its solid background, excluding the system nav bar.
        # A fixed 74 dp must be identical for LTR and RTL at the emulator's 360 dpi.
        def pixel(x,y):
            k=start+(y*w+x)*4
            return raw[k:k+3]
        top=h-155
        bar=pixel(3,top)
        while top>h//2 and pixel(3,top-1)==bar:
            top-=1
        bottom=h-155
        while bottom<h and pixel(3,bottom)==bar:
            bottom+=1
        assert abs((bottom-top)-167)<=2, (slot,top,bottom,bottom-top)
        points=[]
        for y in range(top,min(h,top+126)):
            for x in range(left,right):
                k=start+(y*w+x)*4
                if raw[k:k+3]==target:
                    points.append((x,y))
        assert points, ("missing selected pill",slot)
        xs,ys=zip(*points)
        pw,ph=max(xs)-min(xs)+1,max(ys)-min(ys)+1
        assert abs(pw-144)<=4 and abs(ph-72)<=4, (slot,pw,ph)
        assert abs(min(ys)-top-25)<=2, (slot,min(ys)-top)
        assert abs((min(xs)+max(xs))/2-(left+right)/2)<=3, (slot,min(xs),max(xs))
    theme_mode(2,True)
    assert screen_color()==sys_color("system_neutral1_900")
    verify_pill(0)
    shot("dynamic-dark")
    tap("Menu")
    verify_pill(3)
    shot("dynamic-menu")
    tap("Home")
    theme_mode(1,True)
    assert screen_color()==blend("fafaff",sys_color("system_accent1_200"),.08)
    shot("dynamic-light")
    theme_mode(3,True)
    assert screen_color()=="000000"
    shot("dynamic-oled")
    theme_mode(2,False)
    assert screen_color()=="1c1c1e"
    shot("brand-dark")
    shell("am","force-stop",pkg)
    shell("run-as",pkg,"mkdir","-p","shared_prefs")
    seed("shared_prefs/appearance.xml",b'<map><int name="theme" value="2" /><boolean name="dynamic" value="true" /><boolean name="ar" value="true" /></map>')
    launch()
    shot("arabic")
    find("القائمة")
    verify_pill(3)
finally:
    shot("final")
    (out/"crashes.txt").write_bytes(adb("logcat","-b","crash","-d"))
