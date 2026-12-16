import json, re, sys, time, urllib.request, urllib.parse
from html.parser import HTMLParser
UA={"User-Agent":"Mozilla/5.0 (X11; Linux x86_64) name-screen","Accept-Language":"en"}
def get(url, data=None, hdr=None):
    h=dict(UA); h.update(hdr or {})
    req=urllib.request.Request(url, data=data, headers=h)
    try:
        with urllib.request.urlopen(req, timeout=30) as r: return r.status, r.read().decode("utf-8","replace")
    except urllib.error.HTTPError as e: return e.code, ""
    except Exception as e: return -1, str(e)
class T(HTMLParser):
    def __init__(s): super().__init__(); s.t=[]
    def handle_data(s,d):
        d=d.strip()
        if d: s.t.append(d)
norm=lambda s: re.sub(r"[^a-z0-9]","",s.lower())
out={}
for name in sys.argv[1:]:
    r={"play":{}, "tm":None, "dns":{}}
    for hl,gl in (("de","DE"),("en","US")):
        st,html=get("https://play.google.com/store/search?"+urllib.parse.urlencode({"q":name,"c":"apps","hl":hl,"gl":gl}))
        p=T(); p.feed(html)
        hits=sorted({t for t in p.t if norm(t).startswith(norm(name)) and len(t)<60})
        r["play"][gl]=[st,hits[:5]]
        time.sleep(0.7)
    st,body=get("https://www.tmdn.org/tmview/api/search/results?translate=true",
        json.dumps({"criteria":"C","basicSearch":name.lower(),"page":"1","pageSize":"10"}).encode(),
        {"Content-Type":"application/json"})
    try:
        j=json.loads(body); tms=j.get("tradeMarks",[])
        r["tm"]=[st, j.get("totalResults"), [(t.get("tmName"),t.get("tmOffice"),t.get("niceClass"),t.get("tradeMarkStatus")) for t in tms[:6]]]
    except Exception: r["tm"]=[st,"parse-fail",body[:120]]
    n=name.lower().replace(" ","")
    for tld,url in (("com",f"https://rdap.verisign.com/com/v1/domain/{n}.com"),("app",f"https://pubapi.registry.google/rdap/domain/{n}.app"),("de",f"https://rdap.denic.de/domain/{n}.de")):
        r["dns"][tld]=get(url)[0]
    out[name]=r
    print(name, "| DE", r["play"]["DE"], "| US", r["play"]["US"], "| TM", r["tm"][:2], [x[0] for x in (r["tm"][2] if isinstance(r["tm"][2],list) else [])][:6], "| DNS", r["dns"], flush=True)
json.dump(out, open(sys.argv[0].rsplit("/",1)[0]+"/result.json","w"), indent=1, ensure_ascii=False)
