import sys,cv2,numpy as np,plate; from sched import *
W,H=1080,1920; hor=.60
base=np.asarray(plate.night(W,H,hor,[])).astype(np.float32)/255
g0=plate.grad; plate.grad=lambda h,w,s:g0(h,w,s)*0; a=np.asarray(plate.night(W,H,hor,[])).astype(int); plate.grad=lambda h,w,s:g0(h,w,s)*0+.8; b=np.asarray(plate.night(W,H,hor,[])).astype(int); plate.grad=g0
sil=(np.abs(a-b).max(2)<6).astype(np.float32); sil[:int(H*hor-190)]=0; sil=cv2.GaussianBlur(sil,(0,0),.7)[...,None]
src={k:plate.burst(k,700).astype(np.float32) for k in {q[1] for q in BU}}; col={}
for k,s in src.items(): c=s.reshape(-1,3); c=c[c.sum(1)>.8]; col[k]=c.mean(0) if len(c) else np.array([1,.7,.4])
yy,xx=np.mgrid[0:H,0:W].astype(np.float32); rng=np.random.default_rng(2)
i0,st=int(sys.argv[1]),int(sys.argv[2])
for f in range(i0,NR,st):
    t=f/24; im=base*(.42+.58*min(1,max(0,(t-DROP)*4))); add_=np.zeros((H,W,3),np.float32)
    for bt,k,x,y,d,g in BU:
        a=t-bt
        if -.45<a<0:      # rising streak
            p=(a+.45)/.45; yh=y+(H*hor-y)*(1-p)**1.7+20; 
            for q in range(26): yy1=int(yh+q*7*(1-p*.6)); xx1=int(x+(1-p)*30*np.sin(k.__hash__()%7)); cv2.circle(add_,(xx1,yy1),2 if q else 4,tuple(float(v) for v in col[k]*(1-q/26)*.9),-1,cv2.LINE_AA)
        e=env(a)*g
        if e<.02 or a>2.6: continue
        s=(1-np.exp(-a*6.5))*.93+.10*min(a,1.5)/1.5; S=src[k]; D=max(8,int(d*s)); h,w=S.shape[:2]; z=D/max(h,w); B=cv2.resize(S,(max(4,int(w*z)),max(4,int(h*z))),interpolation=cv2.INTER_AREA if z<1 else cv2.INTER_LINEAR); h,w=B.shape[:2]
        Y,X=np.mgrid[0:h,0:w]; r=np.hypot((X-w/2)/(w/2),(Y-h/2)/(h/2)); hol=np.clip((r-(a-.55)*.75)*1.5+.25*(a<1.3),0,1)**1.3; B=B*hol[...,None]
        if a>.8: B=B*(1-min(1,(a-.8)*1.2)*.75*cv2.resize(rng.random((h//5+1,w//5+1)).astype(np.float32),(w,h),interpolation=cv2.INTER_NEAREST))[...,None]
        B=np.clip(B*e*1.05,0,1.4); x0,y0=int(x-w/2),int(y-h/2+34*a*a); X0,Y0,X1,Y1=max(x0,0),max(y0,0),min(x0+w,W),min(y0+h,H)
        if X1>X0 and Y1>Y0: add_[Y0:Y1,X0:X1]=1-(1-np.clip(add_[Y0:Y1,X0:X1],0,1))*(1-np.clip(B[Y0-y0:Y1-y0,X0-x0:X1-x0],0,1))
        add_+=(np.exp(-((xx-x)**2+(yy-y)**2)/(d*.6)**2)*.20*e)[...,None]*col[k].astype(np.float32)
    sky=1-(1-im)*(1-np.clip(add_,0,1)); fl=min(flash(t),2.2); city=im*(1+.22*fl); out=sky*(1-sil)+city*sil
    cv2.imwrite(f'sky/{f:04d}.jpg',(np.clip(out,0,1)*255).astype('uint8')[:,:,::-1],[1,95])
