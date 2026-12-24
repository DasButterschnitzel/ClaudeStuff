import soundfile as sf,numpy as np,subprocess,sys,random
from scipy.signal import resample_poly,butter,sosfilt
SR=48000; TL=14.25; N=int(TL*SR)
def load(f):
    y,sr=sf.read(f,always_2d=True); y=y[:,:2] if y.shape[1]>1 else np.repeat(y,2,1)
    if sr!=SR: from math import gcd; g=gcd(sr,SR); y=resample_poly(y,SR//g,sr//g,axis=0)
    return y
def put(m,y,t,g=1,pan=0):
    i=int(t*SR); s=max(0,-i); y=y[s:]; i=max(i,0); y=y[:max(0,len(m)-i)]; m[i:i+len(y)]+=y*g*np.array([1-max(pan,0),1+min(pan,0)])
def cut(y,a,b,fi=.005,fo=.01):
    z=y[int(a*SR):int(b*SR)].copy(); n=int(fi*SR); q=int(fo*SR); z[:n]*=np.linspace(0,1,n)[:,None]; z[-q:]*=np.linspace(1,0,q)[:,None]; return z
def speed(y,k): n=int(len(y)/k); x=np.linspace(0,len(y)-1,n); return np.stack([np.interp(x,np.arange(len(y)),y[:,c]) for c in (0,1)],1)
def onset(y,a,b):    # exact transient near an expected beat
    e=np.abs(y[int(a*SR):int(b*SR)]).max(1); e=np.convolve(e,np.ones(96)/96,'same'); d=np.diff(e[::48]); return a+(np.argmax(d>d.max()*.5))*48/SR
fw=load('fw.wav'); wh=load('wh.wav'); wh=cut(wh,0,.55,.002,.1); pops=[cut(load(f'pop{i}.wav'),0,.12,.001,.05) for i in (1,2,4)]
rng=np.random.default_rng(1)
def boom(d=1.4,f=55,seed=0):
    t=np.arange(int(d*SR))/SR; r=np.random.default_rng(seed); s=np.sin(2*np.pi*(f*t+30*(1-np.exp(-t*14))/14))*np.exp(-t*5); n=sosfilt(butter(2,900,'low',fs=SR,output='sos'),r.normal(size=len(t)))*np.exp(-t*7)*1.2
    cr=r.normal(size=len(t))*(r.random(len(t))<.0016)*np.clip((t-.12)*6,0,1)*np.exp(-t*2.6)*7; cr=sosfilt(butter(2,[2200,9000],'band',fs=SR,output='sos'),cr); y=s*.9+n*.6; return np.stack([y+cr,y+np.roll(cr,400)],1)
def whoosh(d,up=True):
    t=np.linspace(0,1,int(d*SR)); n=np.random.default_rng(5).normal(size=len(t)); out=np.zeros_like(n); B=2048
    for i in range(0,len(n)-B,B//2):
        p=i/len(n); f=300+(3800 if up else 2600)*(p if up else 1-p)**1.6; s=butter(2,[f*.6,f*1.5],'band',fs=SR,output='sos'); out[i:i+B]+=sosfilt(s,n[i:i+B])*np.hanning(B)
    e=(t**2.2 if up else np.sin(np.pi*t)**1.5); return np.stack([out*e]*2,1)
def finish(m,name):
    sf.write(name+'_raw.wav',m/max(1,np.abs(m).max()*1.02),SR,subtype='FLOAT')
    r=subprocess.run(['ffmpeg','-hide_banner','-i',name+'_raw.wav','-af','loudnorm=I=-14:TP=-1.2:LRA=11:print_format=json','-f','null','-'],capture_output=True,text=True).stderr; import json; j=json.loads(r[r.rindex('{'):])
    subprocess.run(['ffmpeg','-y','-v','error','-i',name+'_raw.wav','-af',f"loudnorm=I=-14:TP=-1.2:LRA=11:linear=true:measured_I={j['input_i']}:measured_TP={j['input_tp']}:measured_LRA={j['input_lra']}:measured_thresh={j['input_thresh']}:offset={j['target_offset']}",'-ar','48000',name+'.wav'])
    print(name,'in',j['input_i'],'LUFS'); print(subprocess.run(f"ffmpeg -hide_banner -i {name}.wav -af ebur128=peak=true -f null - 2>&1 | grep -E 'I:|Peak:'",shell=True,capture_output=True,text=True).stdout)
# ---------- Silvester: ticks -> drop 2.5 -> 2 bars -> last 3 bars of the track -> hit 12.5
cfs,cf=load('cfs.wav'),load('cf.wav'); o_tick=onset(cfs,.4,.6); o_drop=onset(cf,16.4,16.65); o_b=onset(cf,88.4,88.65); print('tick',o_tick,'drop',o_drop,'splice',o_b,'final hit',onset(cf,94.2,94.8))
m=np.zeros((N,2)); put(m,cut(cfs,0,2.44+0),0.5-o_tick,1.5); pre=.012
put(m,cut(cf,16.5-pre,20.5-pre,.004,.012),2.5-pre); put(m,cut(cf,88.5-pre,88.5+7.8,.012,1.4),6.5-pre)
put(m,whoosh(2.0),.5,.32); put(m,boom(1.8,50,1),2.5,.55)
sys.path.insert(0,'../ny'); import sched
for i,(t,k,x,y,d,g) in enumerate(sched.BU):
    if t>2.6: put(m,boom(1.2,60+(i*7)%25,i),t,.17*min(1.2,d/400),(x-540)/900)
y=fw[int(25*SR):int(25*SR)+N]; e=np.ones(len(y)); e[:int(2.5*SR)]=0; put(m,y*e[:,None],0,.55)
put(m,wh,3.05,.30); put(m,speed(wh,.8),8.0,.22)
for t in (9.0,9.5): put(m,pops[0],t+.05,.6)
put(m,pops[2],4.5,.6); [put(m,whoosh(.7,False),t,.35,-.3) for t in (5.0,6.0,7.0)]
finish(m,'silvester')
# ---------- Neujahr
bb=load('bb.wav'); B=60/115; m=np.zeros((N,2)); od=[onset(bb,1.04+k*B-.09,1.04+k*B+.12) for k in (0,4,8,12,24)]; print('bb downbeats',np.round(od,3),'expected',[round(1.04+k*B,3) for k in (0,4,8,12,24)])
put(m,cut(bb,.55,16.6,.02,1.0),0); K=lambda k:.49+k*B
for i in range(4): put(m,speed(pops[i%3],.8+.12*i),K(i)-.01,1.0); put(m,boom(.5,90,i),K(i),.10)
for k,p in ((4,0),(5,1),(6,2)): put(m,speed(pops[1],1.3),K(k),.5)
put(m,whoosh(.8,False),K(5.6),.5); [put(m,whoosh(.9,False),K(k),.3) for k in (19,21.5)]; exec(open('../ny/ridet.py').read())
for i,(t0,tx) in enumerate(RD): put(m,speed(wh,1.0+.07*i),t0+.45,.20); put(m,pops[2],tx,.45); put(m,speed(pops[0],.75),tx+.66,.6)
put(m,pops[1],K(12.5)+.1,.6); put(m,boom(1.4,60,3),K(24),.4)
finish(m,'neujahr')
