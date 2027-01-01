"""Drives the app over adb and takes screenshots. Every step is best effort; crashes end up in crash.txt."""
import html, os, re, subprocess, sys, time, traceback
os.makedirs("shots", exist_ok=True)
log = open("shots/log.txt", "w")
def sh(c, t=60):
    try: return subprocess.run("adb " + c, shell=True, capture_output=True, text=True, timeout=t).stdout
    except subprocess.TimeoutExpired: return ""
n = 0
def shot(name):
    global n; n += 1; time.sleep(0.8)
    subprocess.run(f"adb exec-out screencap -p > shots/{n:02d}-{name}.png", shell=True)
def nodes():
    sh("shell uiautomator dump /sdcard/u.xml"); x = sh("shell cat /sdcard/u.xml")
    return [(html.unescape(m[0] or m[1]), [int(v) for v in re.findall(r"\d+", m[2])]) for m in re.findall(r'text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="([^"]*)"', x)]
def tap(what, last=False):
    for _ in range(3):
        l = [b for t, b in nodes() if t == what or (what.endswith("*") and t.startswith(what[:-1]))]
        if l:
            b = l[-1 if last else 0]; sh(f"shell input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(1.2); return True
        time.sleep(1)
    log.write(f"NOT FOUND {what}: {[t for t, _ in nodes() if t]}\n"); log.flush(); return False
def xy(x, y): sh(f"shell input tap {x} {y}"); time.sleep(1)
def swipe(a, b, c, d, ms=400): sh(f"shell input swipe {a} {b} {c} {d} {ms}"); time.sleep(0.6)
def path(pts, hold=0):
    # Real fingers send many events; fill in the gaps.
    d = [pts[0]]
    for (a, b), (c, e) in zip(pts, pts[1:]):
        k = max(1, int(((c-a)**2 + (e-b)**2) ** .5 // 35)); d += [(a+(c-a)*i//k, b+(e-b)*i//k) for i in range(1, k+1)]
    pts = d
    cmd = f"input motionevent DOWN {pts[0][0]} {pts[0][1]};" + "".join(f"input motionevent MOVE {x} {y};" for x, y in pts[1:])
    if hold: cmd += f"sleep {hold};"
    sh(f'shell "{cmd} input motionevent UP {pts[-1][0]} {pts[-1][1]}"', 90); time.sleep(0.8)
def back(): sh("shell input keyevent 4"); time.sleep(1.2)
def step(f):
    try: f()
    except Exception: log.write(traceback.format_exc()); log.flush()

APP = "com.foldcalendar.app"
sh("install -r app/build/outputs/apk/release/app-release.apk", 180)
sh("root"); time.sleep(4); sh("wait-for-device")
sh("shell setprop persist.sys.timezone Europe/Bratislava"); sh("shell cmd alarm set-timezone Europe/Bratislava")
CAL = "content://com.android.calendar"
def insert(uri, **v):
    b = " ".join(f"--bind {k}:{'i' if isinstance(x, int) and x < 2**31 else 'l' if isinstance(x, int) else 's'}:{x!r}" if not isinstance(x, str) else f"--bind {k}:s:'{x}'" for k, x in v.items())
    r = subprocess.run(["adb", "shell", f"content insert --uri '{uri}' {b}"], capture_output=True, text=True); log.write(f"{uri} {r.stdout} {r.stderr}\n"); log.flush()
import datetime, zoneinfo
Z = zoneinfo.ZoneInfo("Europe/Bratislava"); now = datetime.datetime.now(Z)
def seed():
    for i, (n, c) in enumerate((("Osobny", 0xFF2F5BEA), ("Praca", 0xFF33B679)), 1):
        insert(CAL + "/calendars?caller_is_syncadapter=true&account_name=me&account_type=LOCAL", account_name="me", account_type="LOCAL", name=n, calendar_displayName=n, calendar_color=c - 2**32, calendar_access_level=700, ownerAccount="me", visible=1, sync_events=1)
    print(sh("shell content query --uri content://com.android.calendar/calendars --projection _id:calendar_displayName"))
    mon = (now - datetime.timedelta(days=now.weekday())).replace(minute=0, second=0, microsecond=0)
    def ev(day, h, m, mins, title, cal=1, **k):
        a = int((mon + datetime.timedelta(days=day)).replace(hour=h, minute=m).timestamp() * 1000)
        insert(CAL + "/events", calendar_id=cal, title=title, dtstart=a, dtend=a + mins * 60000, eventTimezone="Europe/Bratislava", **k)
    ev(0, 8, 30, 45, "Porada", 2); ev(0, 10, 0, 90, "Zubar", 1, eventLocation="Poliklinika"); ev(0, 10, 30, 60, "Telefonat s dodavatelom", 2); ev(0, 18, 0, 60, "Trening")
    ev(1, 9, 0, 120, "Balenie objednavok", 2); ev(1, 14, 30, 60, "Stretnutie s Alenou"); ev(1, 16, 0, 60, "Zavolat igorovej pravnicke"); ev(2, 14, 0, 60, "Kava s Petrom"); ev(3, 19, 0, 300, "Silvestrovska oslava"); ev(5, 11, 0, 60, "Obed u rodicov"); ev(6, 16, 0, 60, "Prechadzka")
    a = int(mon.replace(hour=20, minute=0).timestamp() * 1000)
    insert(CAL + "/events?caller_is_syncadapter=true&account_name=me&account_type=LOCAL", calendar_id=1, title="Joga", dtstart=a, duration="P3600S", rrule="FREQ=WEEKLY", eventTimezone="Europe/Bratislava", _sync_id="joga1")
    ev(9, 13, 0, 60, "Servis auta"); ev(-4, 9, 0, 30, "Posta", 2)
    d = datetime.datetime(mon.year, mon.month, mon.day, tzinfo=datetime.timezone.utc)
    for off, n, t in ((1, 1, "Nakupny zoznam"), (8, 5, "Dovolenka hory")):
        a = int((d + datetime.timedelta(days=off)).timestamp() * 1000); insert(CAL + "/events", calendar_id=1, title=t, dtstart=a, dtend=a + n * 86400000, eventTimezone="UTC", allDay=1, description="mlieko, chlieb, maslo")
def dump(what): log.write(what + "\n" + sh("shell content query --uri content://com.android.calendar/events --projection _id:title:dtstart:dtend:duration:rrule:allDay:eventStatus:deleted:original_id:hasAlarm") + sh("shell content query --uri content://com.android.calendar/reminders") + "\n"); log.flush()
def inst(what):
    a = int(now.timestamp() * 1000) - 2 * 86400000
    log.write(f"INST {what}\n" + "".join(x + "\n" for x in sh(f"shell content query --uri content://com.android.calendar/instances/when/{a}/{a + 24 * 86400000} --projection event_id:title:begin:eventStatus").splitlines() if "Kino" in x or "Joga" in x)); log.flush()
def size(w, h, dens): sh(f"shell wm size {w}x{h}"); sh(f"shell wm density {dens}"); time.sleep(3)
def start(): sh(f"shell am start -W -n {APP}/.MainActivity"); time.sleep(3)
def views(p):
    for v in ("Deň", "Týždeň", "Mesiac", "Rok"): tap(v); shot(p + "-" + v.replace("ň", "n").replace("ý", "y").replace("ž", "z"))
def first():
    sh("shell settings put system accelerometer_rotation 0"); size(1080, 1728, 420); start(); shot("cover"); xy(500, 700); time.sleep(3); shot("ask"); xy(540, 1000)
    for p in ("READ_CALENDAR", "WRITE_CALENDAR"): sh(f"shell pm grant {APP} android.permission.{p}")
    seed(); sh(f"shell am force-stop {APP}"); start(); xy(500, 700); time.sleep(3); views("phone")
def phone():
    tap("Týždeň"); tap("Ďalšia strana"); time.sleep(1); shot("phone-week-right"); tap("Deň"); tap("Dnes *"); time.sleep(1)
    sh('shell "input motionevent DOWN 900 900"'); [sh(f"shell input motionevent MOVE {x} 900") for x in range(860, 420, -40)]; shot("phone-leaf"); sh("shell input motionevent UP 440 900"); time.sleep(2); shot("phone-leaf-done"); tap("Dnes *"); time.sleep(1)
    tap("Pridať udalosť"); time.sleep(1); sh("shell input text 'Kino'"); back(); shot("phone-new"); tap("Každý týždeň"); tap("Uložiť"); time.sleep(2); shot("phone-saved"); inst("before")
    tap("Zubar"); shot("phone-event"); tap("Upraviť"); time.sleep(1); tap("10:00"); shot("phone-time"); back(); tap("Celý deň"); shot("phone-edit"); tap("Uložiť"); time.sleep(2); shot("phone-edited"); dump("Zubar all day")
    tap("Trening"); tap("Vymazať"); tap("Vymazať", True); time.sleep(2); tap("Kino"); shot("phone-series"); tap("Vymazať"); shot("phone-series-delete"); tap("Len tento"); time.sleep(2); shot("phone-deleted"); dump("deleted"); inst("Kino deleted once"); tap("Joga"); tap("Vymazať"); tap("Len tento"); time.sleep(2); inst("Joga deleted once")
    log.write("TODAY %s\n" % [t for t, _ in nodes() if t in ("Kino", "Joga")])
    for _ in range(7): tap("Ďalšia strana")
    shot("phone-next-week"); log.write("NEXT %s\n" % [t for t, _ in nodes() if t in ("Kino", "Joga")]); tap("Dnes *"); time.sleep(1)
    tap("Poznámky…"); time.sleep(1); sh("shell input text 'Kupit%skvety%sa%szavolat%sdomov.%sNezabudnut%sna%sbalik!'"); shot("phone-note"); tap("Hotovo"); time.sleep(1); shot("phone-noted")
    tap("Písať perom"); path([(300, 1100), (420, 1040), (560, 1120), (700, 1050)]); tap("Zvýrazňovač"); path([(200, 800), (500, 800)]); shot("phone-pen"); tap("Späť"); shot("phone-pen-undo"); tap("Hotovo")
    sh(f"shell am force-stop {APP}"); start(); xy(500, 700); time.sleep(3); tap("Deň"); shot("phone-restart")
    tap("Hľadať"); time.sleep(1); tap("Názov*"); sh("shell input text 'obje'"); time.sleep(1); shot("phone-search"); back(); back()
    settings()
def topic(name, wide=False):
    if not wide: tap("Späť na nastavenia")
    tap(name)
def settings():
    tap("Nastavenia"); shot("set-list"); tap("Vzhľad"); shot("set-look"); tap("Téma Ľadová"); tap("Podčiarknutý") or (swipe(500, 1400, 500, 500), tap("Podčiarknutý")); swipe(500, 1500, 500, 300); tap("Podčiarknutý"); tap("Štvorčeky"); shot("set-look2")
    topic("Písmo"); shot("set-type"); tap("Elegancia"); shot("set-type-elegancia"); tap("Celá apka"); swipe(500, 1500, 500, 700); shot("set-type-app"); tap("JetBrains Mono"); shot("set-type-mono"); swipe(500, 900, 500, 1600); swipe(500, 900, 500, 1600); tap("Rukopis"); swipe(500, 1500, 500, 700); shot("set-type-hand"); tap("Reenie Beanie")
    topic("Obálka a otvorenie"); shot("set-cover"); topic("Čo je vytlačené"); shot("set-print"); topic("Udalosti"); shot("set-events"); topic("Kalendáre"); shot("set-calendars"); topic("Ovládanie"); shot("set-handling")
    topic("Záloha a obnovenie"); shot("set-backup"); tap("Uložiť zálohu"); time.sleep(3); shot("set-save"); tap("SAVE") or tap("Save"); time.sleep(3); shot("set-saved")
    topic("O aplikácii"); shot("set-about"); tap("Späť na nastavenia"); tap("Zavrieť nastavenia"); time.sleep(1); views("styled")
    tap("Deň"); tap("Nastavenia"); tap("Záloha a obnovenie"); tap("Obnoviť pôvodné"); shot("set-reset"); tap("Vrátiť"); shot("set-reset-done"); tap("Obnoviť zo zálohy"); time.sleep(3); shot("set-pick"); tap("FoldCalendar*"); time.sleep(3); shot("set-import"); tap("Obnoviť"); time.sleep(2); shot("set-imported")
    tap("Obnoviť pôvodné"); tap("Vrátiť"); time.sleep(1); back(); back(); time.sleep(1); shot("reset-day")
SETS = ("Elegancia", "Zápisník", "Moderná", "Retro", "Písací stroj", "Školská", "Kniha")
THEMES = ("Kraft", "Ružová", "Šalviová", "Levanduľová", "Slnečná", "Morská", "Noviny")
def styles():
    size(2184, 1968, 380); start()
    for i, (s, t) in enumerate(zip(SETS, THEMES)):
        tap("Nastavenia"); tap("Vzhľad"); tap("Téma " + t); tap("Písmo"); tap(s); time.sleep(1)
        if i in (0, 3): shot("wide-set-" + str(i))
        tap("Zavrieť nastavenia"); tap(("Deň", "Týždeň", "Mesiac", "Rok")[i % 4]); shot("style-" + str(i))
    sh("shell cmd uimode night yes"); time.sleep(2)
    for i, t in enumerate(("Polnoc", "Tabuľa", "Espresso", "Čierna")):
        tap("Nastavenia"); tap("Vzhľad"); swipe(1500, 1500, 1500, 800); tap("Téma " + t)
        if i == 0: shot("wide-set-night")
        tap("Zavrieť nastavenia"); tap(("Deň", "Týždeň", "Mesiac", "Rok")[i % 4]); shot("night-" + str(i))
    sh("shell cmd uimode night no"); time.sleep(1); tap("Nastavenia"); tap("Záloha a obnovenie"); tap("Obnoviť pôvodné"); tap("Vrátiť"); tap("Zavrieť nastavenia")
def wide():
    size(2184, 1968, 380); start(); shot("wide-as-is"); views("wide"); tap("Mesiac")
    xy(500, 900); shot("wide-month-pick"); tap("Týždeň"); tap("Ďalšia strana"); time.sleep(1); shot("wide-week-next"); tap("Dnes *"); time.sleep(1)
    sh('shell "input motionevent DOWN 1700 900; ' + "".join(f"input motionevent MOVE {x} 900; " for x in range(1640, 900, -60)) + '"'); shot("wide-leaf"); sh("shell input motionevent UP 920 900"); time.sleep(2); shot("wide-leaf-done")
    tap("Deň"); tap("Marec"); time.sleep(1); shot("wide-tab"); tap("Dnes *"); time.sleep(1); tap("Pridať udalosť"); shot("wide-new"); back(); back()
def night():
    sh("shell cmd uimode night yes"); time.sleep(2); tap("Deň"); shot("wide-night"); tap("Mesiac"); shot("wide-night-month"); sh("shell cmd uimode night no"); time.sleep(1)
def other():
    size(1968, 2184, 380); tap("Mesiac"); shot("tall-month"); tap("Deň"); shot("tall-day")
    sh("shell settings put system font_scale 1.3"); time.sleep(2); size(1080, 1728, 420); shot("phone-bigfont"); tap("Týždeň"); shot("phone-bigfont-week"); sh("shell settings put system font_scale 1.0")
    log.write(sh(f"shell am start -W -a android.intent.action.VIEW -d content://com.android.calendar/time/{int(now.timestamp() * 1000) + 40 * 86400000} {APP}")); time.sleep(2); shot("jump")
    size(1728, 1080, 420); shot("cover-landscape")
def find(what):
    for _ in range(7):
        if any(t == what for t, _ in nodes()): return tap(what)
        swipe(540, 1450, 540, 950, 500)
    log.write("MISSING " + what + "\n"); return False
def find(what):
    for _ in range(7):
        if any(t == what for t, _ in nodes()): return tap(what)
        swipe(540, 1450, 540, 950, 500)
    log.write("MISSING " + what + "\n"); return False
def head():
    views("head"); tap("Písať perom"); path([(300, 1000), (500, 900), (700, 1000)]); tap("Hotovo"); shot("head-ink")
    tap("Nastavenia"); tap("Udalosti"); find("Vo farbe kalendára (inak čierne)"); shot("head-set"); tap("Späť na nastavenia"); tap("Zavrieť nastavenia"); shot("head-colored"); tap("Nastavenia"); tap("Udalosti"); find("Vo farbe kalendára (inak čierne)"); tap("Späť na nastavenia"); tap("Písmo"); tap("Písací stroj"); tap("Späť na nastavenia"); tap("Zavrieť nastavenia"); shot("head-courier")
    tap("Nastavenia"); tap("Písmo"); tap("Klasika"); tap("Späť na nastavenia"); tap("Zavrieť nastavenia")
    sh(f"shell am start -W -a android.intent.action.VIEW -d content://com.android.calendar/time/{int((now + datetime.timedelta(days=(datetime.date(2027, 1, 1) - now.date()).days)).timestamp() * 1000)} {APP}"); time.sleep(2); shot("head-holiday"); tap("Dnes *")
def full():
    # A day that doesn't fit: whole days on top, many events, long notes and a drawing, all scrolling together.
    mon = (now - datetime.timedelta(days=now.weekday())).replace(minute=0, second=0, microsecond=0)
    def at(d, h, n, t, c=1):
        a = int((mon + datetime.timedelta(days=d)).replace(hour=h).timestamp() * 1000); insert(CAL + "/events", calendar_id=c, title=t, dtstart=a, dtend=a + n * 3600000, eventTimezone="Europe/Bratislava")
    for i in range(7, 19): at(0, i, 1, f"Udalost cislo {i}", 1 + i % 2)
    at(-1, 20, 40, "Sluzobna cesta"); at(-1, 22, 13, "Nocna zmena")
    a = int(datetime.datetime(now.year, now.month, now.day, tzinfo=datetime.timezone.utc).timestamp() * 1000) if now.weekday() == 0 else 0
    if a: insert(CAL + "/events", calendar_id=1, title="Skuska celodenna", dtstart=a, dtend=a + 86400000, eventTimezone="UTC", allDay=1, eventLocation="Senica")
    time.sleep(2); tap("Deň"); shot("full-top"); swipe(500, 1300, 500, 500, 300); time.sleep(1); shot("full-mid"); [swipe(500, 1300, 500, 400, 200) for _ in range(3)]; time.sleep(1); shot("full-end")
    tap("Poznámky…"); time.sleep(1)
    for i in range(12): sh(f"shell input text 'Poznamka%scislo%s{i}'"); sh("shell input keyevent 66")
    tap("Hotovo"); time.sleep(1); [swipe(500, 1300, 500, 300, 200) for _ in range(5)]; time.sleep(1); shot("full-notes")
    tap("Písať perom"); path([(300, 800), (500, 700), (700, 800)]); shot("full-ink"); tap("Hotovo"); swipe(500, 600, 500, 900, 600); time.sleep(1); shot("full-ink-moved")
    sh('shell "input motionevent DOWN 900 900; ' + "".join(f"input motionevent MOVE {x} 900; " for x in range(860, 500, -40)) + '"'); shot("full-leaf"); sh("shell input motionevent UP 520 900"); time.sleep(2); shot("full-next"); tap("Predošlá strana"); time.sleep(2); shot("full-back")
    tap("Mesiac"); shot("full-month"); tap("Týždeň"); shot("full-week")
    tap("Nastavenia"); tap("Písmo"); swipe(500, 1300, 500, 1000, 600); tap("Udalosti", True); shot("full-set"); tap("Elegancia"); find("Ako nadpisy"); shot("full-set2"); tap("Späť na nastavenia"); tap("Zavrieť nastavenia"); tap("Deň"); shot("full-font")
    size(2184, 1968, 380); time.sleep(1); shot("full-wide"); swipe(600, 1300, 600, 700, 300); time.sleep(1); shot("full-wide-scrolled"); tap("Mesiac"); shot("full-wide-month"); swipe(1600, 1300, 1600, 500, 300); time.sleep(1); shot("full-wide-month-scrolled")
def options():
    for n, (m, r) in enumerate((("Vyfarbený", "Bodky"), ("Podčiarknutý", "Štvorčeky"), ("Krúžok perom", "Čistý"))):
        tap("Nastavenia"); tap("Vzhľad"); find(m); find(r); shot("opt-look-" + str(n)); tap("Späť na nastavenia"); tap("Zavrieť nastavenia"); tap("Deň"); shot("opt-day-" + str(n)); tap("Mesiac"); shot("opt-month-" + str(n))
    tap("Nastavenia"); tap("Čo je vytlačené"); [tap(x) for x in ("Meniny", "Slovenské sviatky", "Číslo týždňa", "Podfarbený víkend v mesiaci", "Východ a západ slnka, mesiac")]; find("5:00"); find("22:00"); shot("opt-print")
    tap("Späť na nastavenia"); tap("Udalosti"); find("2 h"); find("Bez pripomienky"); find("Prejdené udalosti vyblednú"); find("Vo farbe kalendára"); shot("opt-events")
    tap("Späť na nastavenia"); tap("Ovládanie"); tap("List sa ohýba ako papier"); tap("Bočné chlopne s mesiacmi"); tap("Späť na nastavenia"); tap("Kalendáre"); tap("Praca"); shot("opt-cal"); tap("Späť na nastavenia"); tap("Písmo"); tap("Písací stroj"); tap("Späť na nastavenia"); tap("Zavrieť nastavenia"); views("opt-all")
    tap("Deň"); swipe(900, 900, 300, 900, 200); time.sleep(1); shot("opt-swiped"); tap("Pridať udalosť"); back(); shot("opt-new")
def styl():
    # The display of the Z Fold 8 in two thirds; the emulator cuts anything wider than 1920.
    size(1632, 1232, 280); sh(f"shell am force-stop {APP}"); start(); xy(800, 600); time.sleep(3); tap("Týždeň"); shot("s1-week")
    names = ("Pôvodný tieň", "Jemný ohyb", "Dva listy", "Krúžková väzba", "Červená niť")
    def turn(name):
        f = subprocess.Popen(["adb", "shell", "input swipe 1480 700 450 700 7000"]); time.sleep(3); subprocess.run(f"adb exec-out screencap -p > shots/{name}-a.png", shell=True); time.sleep(1.2); subprocess.run(f"adb exec-out screencap -p > shots/{name}-b.png", shell=True); f.wait(); time.sleep(1.5); shot(name + "-done")
    for st in (1, 2):
        for i, n in enumerate(names):
            tap("Nastavenia"); tap("Vzhľad"); tap(f"Štýl {st}"); tap(n)
            if i in (0, 2): shot(f"set-{st}-{i}")
            tap("Zavrieť nastavenia"); time.sleep(1); shot(f"s{st}-{i}"); turn(f"s{st}-{i}-leaf")
            tap("Dnes") if st == 2 else tap("Dnes *")
    tap("Nastavenia"); tap("Dva listy"); tap("Zavrieť nastavenia")
    views("s2"); tap("Mesiac"); xy(470, 600); shot("s2-month-pick"); tap("Týždeň"); tap("Marec"); time.sleep(1); shot("s2-march"); tap("Ďalšia strana"); time.sleep(1.5); shot("s2-next"); tap("Dnes"); time.sleep(1.5)
    tap("Písať perom"); path([(470, 800), (600, 730), (730, 800)]); shot("s2-pen"); tap("Späť"); tap("Hotovo"); tap("Pridať udalosť"); shot("s2-new"); back(); back(); tap("Hľadať"); shot("s2-search"); back(); back()
    sh("shell cmd uimode night yes"); time.sleep(2); shot("s2-night"); sh("shell cmd uimode night no"); time.sleep(1)
    size(1232, 1632, 280)
    for r in (0, 1): sh(f"shell settings put system user_rotation {r}"); time.sleep(3); views(f"s2-tall{r}")
    sh("shell settings put system user_rotation 0"); time.sleep(2)
    size(832, 1314, 280); views("s2-cover"); size(1314, 832, 280); shot("s2-cover-wide"); size(1632, 1232, 280); sh("shell settings put system font_scale 1.3"); time.sleep(2); tap("Týždeň"); shot("s2-bigfont"); sh("shell settings put system font_scale 1.0")
    size(1632, 1232, 360); time.sleep(1); shot("s2-zoomed")
import sys
runs = [f for f in (first, phone, styles, options, head, full, wide, night, other, styl) if len(sys.argv) < 2 or f.__name__ in sys.argv[1:]]
for f in runs: step(f)
open("shots/crash.txt", "w").write(sh("logcat -d -b crash")[-20000:]); open("shots/app.txt", "w").write(sh("logcat -d -s FoldCalendar")[-8000:])
