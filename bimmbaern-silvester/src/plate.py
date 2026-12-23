import numpy as np, sys
from PIL import Image, ImageFilter, ImageDraw
import glob, random
W,H=1160,2000    # generous plate, cropped per format
fw={i:Image.open(f'fw/Fireworks {i}.jpg').convert('RGB').resize((1500,900),Image.LANCZOS) for i in range(1,5)}
box={'gold':(1,(20,30,270,265)),'green':(1,(265,0,510,240)),'gold2':(1,(500,215,730,440)),'goldb':(1,(290,240,425,375)),'dots':(1,(60,270,260,450)),
     'pink':(2,(20,0,220,185)),'pink2':(2,(530,0,730,175)),'pearl':(2,(550,220,710,390)),'pink3':(2,(370,290,510,430)),'pearl2':(2,(245,175,385,310)),
     'red':(3,(20,40,260,270)),'copper':(3,(500,220,730,450)),'palm':(3,(265,0,505,240)),'blue':(4,(20,0,215,195)),'blue2':(4,(520,0,730,170)),'teal':(4,(35,200,290,450)),'cyan':(4,(440,120,595,285)),'blue3':(4,(360,285,510,440))}
def burst(k,d):
    i,b=box[k]; b=[2*x for x in b]; im=Image.open(f'fw/Fireworks {i}.jpg').convert('RGB'); s=im.width/1500
    c=im.crop([int(x*s) for x in b]); r=d/max(c.size); a=np.asarray(c.resize((int(c.width*r),int(c.height*r)),Image.LANCZOS)).astype(float)/255
    h,w=a.shape[:2]; y,x=np.mgrid[0:h,0:w]; m=np.clip((1-np.hypot((x-w/2)/(w/2),(y-h/2)/(h/2)))*7,0,1)[...,None]; return np.clip(a-.03,0,1)*m
def screen(base,k,cx,cy,d,g=1):
    a=burst(k,d)*g; h,w=a.shape[:2]; x0,y0=int(cx-w/2),int(cy-h/2); X0,Y0=max(x0,0),max(y0,0); X1,Y1=min(x0+w,base.shape[1]),min(y0+h,base.shape[0]); s=a[Y0-y0:Y1-y0,X0-x0:X1-x0]
    base[Y0:Y1,X0:X1]=1-(1-base[Y0:Y1,X0:X1])*(1-np.clip(s,0,1))
def grad(H,W,stops):
    y=np.linspace(0,1,H); c=np.array([[int(h[i:i+2],16)/255 for i in (1,3,5)] for _,h in stops]); p=[s for s,_ in stops]; return np.repeat(np.stack([np.interp(y,p,c[:,i]) for i in range(3)],1)[:,None],W,1)
def night(W,H,hor,bursts,seed=4):
    b=grad(H,W,[(0,'#070a2e'),(.28,'#141a6b'),(hor-.12,'#4a1f8c'),(hor-.03,'#b32a7a'),(hor+.03,'#ff7a3c'),(min(hor+.16,.99),'#5a1748'),(1,'#1a0a3a')]); r=np.random.default_rng(seed)
    for _ in range(260): y,x=int(r.random()*H*hor*.9),int(r.random()*(W-3)); b[y:y+2,x:x+2]+=r.random()*.7
    y,x=np.mgrid[0:H,0:W]
    for k,cx,cy,d,g in bursts:
        gl=np.exp(-(((x-cx)**2+(y-cy)**2)/(d*.55)**2)); col=burst(k,60).reshape(-1,3); col=col[col.sum(1)>.8].mean(0) if (col.sum(1)>.8).any() else np.array([1,.7,.4]); b+=gl[...,None]*col*.20*g
    b=np.clip(b,0,1)
    for q in bursts: screen(b,*q)
    im=Image.fromarray((np.clip(b,0,1)*255).astype('uint8')); d=ImageDraw.Draw(im); rr=random.Random(seed); hy=H*hor
    for lay,(c,wmin,wmax,hm) in enumerate((((92,28,104),26,60,70),((44,16,74),36,84,100))):
        X=-10; d.rectangle([0,hy+30*lay+2,W,H],fill=c)
        while X<W:
            w=rr.randint(wmin,wmax); h=rr.randint(int(hm*.45),hm); y0=hy+30*lay-h
            d.rectangle([X,y0,X+w,H if lay else hy+90],fill=c); t=rr.random()
            if t<.6: d.polygon([(X-4,y0),(X+w/2,y0-w*.62),(X+w+4,y0)],fill=c)
            elif t<.72: d.rectangle([X+w*.3,y0-hm*.6,X+w*.7,y0],fill=c); d.polygon([(X+w*.24,y0-hm*.6),(X+w/2,y0-hm*1.15),(X+w*.76,y0-hm*.6)],fill=c)
            for wy in range(int(y0+10),int(hy+60),17):
                for wx in range(int(X+7),int(X+w-9),14):
                    if rr.random()<.45: d.rectangle([wx,wy,wx+5,wy+8],fill=(255,196,92) if lay else (240,130,100))
            X+=w+rr.randint(-2,3)
    a=np.asarray(im).astype(float)/255; a+=(np.exp(-((y-hy)/(.055*H))**2)*.42+np.clip((y-hy)/(H-hy),0,1)*.10)[...,None]*np.array([1,.42,.20]); return Image.fromarray((np.clip(a,0,1)*255).astype('uint8'))
def dawn(W,H,sx,sy):
    b=grad(H,W,[(0,'#0f3fb8'),(.18,'#2b6be8'),(.34,'#7a8cf5'),(.45,'#e79adf'),(.54,'#ff9d8f'),(.64,'#ffc06a'),(.74,'#ffe0a0'),(1,'#ffc58a')]); y,x=np.mgrid[0:H,0:W]; r=np.hypot(x-sx,y-sy); a=np.arctan2(y-sy,x-sx)
    ray=(np.sin(a*18)>0).astype(float); ray=np.asarray(Image.fromarray((ray*255).astype('uint8')).filter(ImageFilter.GaussianBlur(1)))/255.
    b+=ray[...,None]*np.array([1,.93,.72])*(.15*np.clip(1-r/1150,0,1))[...,None]; b+=np.exp(-(r/420)**2)[...,None]*np.array([.30,.26,.12])
    dots=((x%16-8)**2+(y%16-8)**2<np.clip((y/H*-1+.42)*26,0,9)); b+=dots[...,None]*.05
    return Image.fromarray((np.clip(b,0,1)*255).astype('uint8'))
