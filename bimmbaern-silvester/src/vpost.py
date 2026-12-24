import cv2,numpy as np,sys,math,os
from PIL import Image,ImageFilter
cv2.setNumThreads(1); LIM=int(sys.argv[4]) if len(sys.argv)>4 else 9999; W,H=1080,1920; k,i0,st=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]); src='f'+k; dst='o'+k; os.makedirs(dst,exist_ok=True); ny=k=='n'
BL,TH,VG=(.38,.93,.10) if ny else (.55,.80,.22)
h=186 if ny else 230; l=Image.open('/home/user/ClaudeStuff/bimmbaern-advent/assets/wappen_comic.png').convert('RGBA'); l=l.resize((round(l.width*h/l.height),h),Image.LANCZOS); p=40; c=Image.new('RGBA',(l.width+80,h+80)); c.paste(l,(p,p)); al=c.getchannel('A')
ring=al.filter(ImageFilter.MaxFilter(7)).filter(ImageFilter.GaussianBlur(.6)); sh=al.filter(ImageFilter.GaussianBlur(11)); w=Image.new('RGBA',c.size,(255,214,110,255)); w.putalpha(ring); w.alpha_composite(c); base=Image.new('RGBA',c.size); s0=Image.new('RGBA',c.size,(8,4,40,255)); s0.putalpha(sh.point(lambda v:int(v*.75))); base.paste(s0,(0,7)); base.alpha_composite(w)
b=np.asarray(base).astype(np.float32)/255; b[...,:3]*=b[...,3:]; b=b[:,:,[2,1,0,3]]; LH,LW=b.shape[:2]
def back(x,s=2.2): x=min(1,max(0,x))-1; return 1+x*x*((s+1)*x+s)
y,x=np.mgrid[0:H,0:W].astype(np.float32); v=((x/W-.5)**2*1.2+(y/H-.5)**2)*2; vg=(1-VG*np.clip(v-.25,0,1))[...,None]; LUM=np.array([.1,.6,.3],np.float32)
for f in range(i0,342,st):
    q=f'{src}/{f:04d}.png'; o=f'{dst}/{f:04d}.png'
    if not os.path.exists(q) or os.path.exists(o) or f>=LIM: continue
    t=f/24; a=cv2.imread(q).astype(np.float32)/255; m=a.max(2,keepdims=True); lum=(a@LUM)[...,None]; hot=a*np.clip((m-TH)/(1-TH),0,1)*np.clip((lum-.42)*3,0,1); g=cv2.GaussianBlur(hot,(0,0),6.5)*.5; s=cv2.resize(hot,(W//4,H//4),interpolation=cv2.INTER_AREA); g+=cv2.resize(cv2.GaussianBlur(s,(0,0),4.9)*.32+cv2.GaussianBlur(s,(0,0),13.5)*.22,(W,H),interpolation=cv2.INTER_LINEAR)
    a=1-(1-a)*(1-np.clip(g*BL,0,1)); m=(a@LUM)[...,None]; a=(m+(a-m)*1.06)*vg
    if ny: X,Y,e=[float(z) for z in open(f'{src}/p{f:04d}.txt').read().split()]; e=back(e); T=6.77
    else: X,Y=118,1640; e=back((t-8.7)/.45); T=8.7
    if e>.02:
        bt=(t-(.49 if ny else 2.5))/((60/115) if ny else .5); r=.035*math.sin(math.pi*bt/2); z=e*(1+.018*abs(math.cos(math.pi*bt))); M=np.array([[z*math.cos(r),-z*math.sin(r),0],[z*math.sin(r),z*math.cos(r),0]],np.float32); M[:,2]=[X-M[0,0]*LW/2-M[0,1]*LH/2,Y-M[1,0]*LW/2-M[1,1]*LH/2]
        L=cv2.warpAffine(b,M,(W,H),flags=cv2.INTER_AREA if 0 else cv2.INTER_LINEAR); a=a*(1-L[...,3:])+L[...,:3]
    cv2.imwrite(o,(np.clip(a,0,1)*255+.5).astype('uint8'),[cv2.IMWRITE_PNG_COMPRESSION,1])
