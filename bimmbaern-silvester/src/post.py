import sys, numpy as np
from PIL import Image, ImageFilter
def logo(im,ny):
    W,H=im.size; k=W/1080; tall=H/W>1.5; h=int((186 if tall else 176)*k) if ny else int((230 if tall else 176)*k); l=Image.open('../../bimmbaern-advent/assets/wappen_comic.png').convert('RGBA'); l=l.resize((round(l.width*h/l.height),h),Image.LANCZOS)
    p=int(40*k); c=Image.new('RGBA',(l.width+2*p,h+2*p)); c.paste(l,(p,p)); al=c.getchannel('A')
    ring=al.filter(ImageFilter.MaxFilter(2*max(1,int(3*k))+1)).filter(ImageFilter.GaussianBlur(.6*k)); sh=al.filter(ImageFilter.GaussianBlur(11*k))
    if ny: x,y=118*k,(1712 if tall else 1254)*k
    else: x,y=(118*k,1640*k) if tall else (92*k,1236*k)
    o=(int(x-c.width/2),int(y-c.height/2)); im=im.convert('RGBA'); L=Image.new('RGBA',im.size)
    L.paste(Image.composite(Image.new('RGBA',c.size,(8,4,40,190)),Image.new('RGBA',c.size),sh),(o[0],o[1]+int(7*k)))
    im.alpha_composite(L); L=Image.new('RGBA',im.size); w=Image.new('RGBA',c.size,(255,214,110,255)); w.putalpha(ring); w.alpha_composite(c); L.paste(w,o); im.alpha_composite(L); return im.convert('RGB')
def finish(src,dst,bloom=.55,thr=.80,grain=.006,vig=.22,sat=1.06):
    im=Image.open(src).convert('RGB'); W,H=im.size; a=np.asarray(im).astype(float)/255; l=a.max(2,keepdims=True)
    lum=(a@[.3,.6,.1])[...,None]; hot=a*np.clip((l-thr)/(1-thr),0,1)*np.clip((lum-.42)*3,0,1); h=Image.fromarray((hot*255).astype('uint8')); g=np.zeros_like(a)
    for r,k in ((.006,.5),(.018,.32),(.05,.22)): g+=np.asarray(h.filter(ImageFilter.GaussianBlur(r*W))).astype(float)/255*k
    a=1-(1-a)*(1-np.clip(g*bloom,0,1)); m=(a@[.3,.6,.1])[...,None]; a=m+(a-m)*sat
    y,x=np.mgrid[0:H,0:W]; v=((x/W-.5)**2*1.2+(y/H-.5)**2)*2; a*=(1-vig*np.clip(v-.25,0,1))[...,None]
    a+=np.random.default_rng(1).normal(0,grain,(H,W,1)); return logo(Image.fromarray((np.clip(a,0,1)*255).astype('uint8')),'n1' in src)
if __name__=='__main__': finish(sys.argv[1],None,**({'bloom':.38,'thr':.93,'vig':.10} if 'n1' in sys.argv[1] else {})).save(sys.argv[2],quality=93)
