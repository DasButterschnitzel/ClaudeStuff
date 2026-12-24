import cv2,numpy as np,math
E=dict(ballett=[(.37,.196),(.45,.194)],ebbelwoi=[(.476,.174),(.589,.168)],elferrat=[(.357,.26),(.467,.255)],garde=[(.373,.294),(.561,.294)],joerg=[(.556,.198),(.66,.187)],lutz=[(.418,.223),(.545,.215)],prinz=[(.54,.269),(.64,.26)],prinzessin=[(.4415,.1976),(.537,.183)],showbaer=[(.5616,.127),(.721,.142)],showbaerin=[(.356,.182),(.5445,.182)],weste=[(.315,.174),(.5175,.174)])
tiles=[]
MAN={('joerg',0):(86,130,20,27),('joerg',1):(170,122,17,22),('lutz',0):(73,126,20,31),('lutz',1):(160,115,19,25),('elferrat',1):(160,116,18,20)}
for n,es in E.items():
    im=cv2.imread(f'tex/{n}.png',-1); h,w=im.shape[:2]; o=im.copy()
    for ei,(u,v) in enumerate(es):
        cx,cy=u*w,v*h; R=int(.030*h); x0,y0=int(cx-R*1.15),int(cy-R*1.15); c=im[y0:y0+int(2.3*R),x0:x0+int(2.3*R),:3].astype(int); mx,mn=c.max(2),c.min(2)
        eye=((mx-mn<45)|(mx<75)).astype('uint8')     # white + pupil = neutral or dark; fur = saturated
        yy,xx=np.mgrid[0:c.shape[0],0:c.shape[1]]; eye[np.hypot(xx-c.shape[1]/2,yy-c.shape[0]/2)>R*1.1]=0
        eye=cv2.morphologyEx(eye,cv2.MORPH_OPEN,np.ones((5,5),np.uint8)); k,lab,st,ce=cv2.connectedComponentsWithStats(eye)
        if k>1:
            i=min(range(1,k),key=lambda i:np.hypot(ce[i][0]-c.shape[1]/2,ce[i][1]-c.shape[0]/2)-st[i][4]*.02); m=(lab==i).astype('uint8')
            ys,xs=np.nonzero(m); cx,cy=x0+(xs.min()+xs.max())/2,y0+(ys.min()+ys.max())/2; rx,ry=np.clip((xs.max()-xs.min())/2,.012*h,.030*h),np.clip((ys.max()-ys.min())/2,.014*h,.032*h)
        else: rx,ry=.02*h,.022*h
        if (n,ei) in MAN:
            a,b,c1,d1=MAN[n,ei]; z=.2*h/240; cx=np.mean([e[0] for e in es])*w+(a-120)*z; cy=np.mean([e[1] for e in es])*h+(b-120)*z; rx,ry=c1*z,d1*z
        ring=[im[int(np.clip(cy+math.sin(a)*ry*1.5,0,h-1)),int(np.clip(cx+math.cos(a)*rx*1.5,0,w-1)),:3] for a in np.linspace(0,6.28,40)]; ring=[q for q in ring if int(q.max())-int(q.min())>70 and q.max()>120]; col=np.median(np.array(ring),0) if ring else np.array([40,120,200])
        S=4; a=np.zeros((h,w),np.float32); P=lambda x,y:(int(x*16),int(y*16))
        l=o[:,:,:3].astype(np.float32); m=np.zeros((h,w),np.uint8); cv2.ellipse(m,P(cx,cy),P(rx*1.12,ry*1.10),0,0,360,255,-1,cv2.LINE_AA,4); m=(m/255.)[...,None]; l=l*(1-m)+col*m
        m=np.zeros((h,w),np.uint8); cv2.ellipse(m,P(cx,cy-ry*.05),P(rx*1.0,ry*.62),0,15,165,255,max(3,int(h*.0055)),cv2.LINE_AA,4); m=(m/255.)[...,None]; l=l*(1-m)+np.array([12,18,30])*m; o[:,:,:3]=l.clip(0,255)
    cv2.imwrite(f'tex/{n}_b.png',o)
    cx=np.mean([e[0] for e in es])*w; cy=np.mean([e[1] for e in es])*h; q=int(.1*h)
    f=lambda z:cv2.resize(z[max(0,int(cy-q)):int(cy+q),max(0,int(cx-q)):int(cx+q),:3],(240,240)); tiles.append(np.vstack([f(im),f(o)]))
cv2.imwrite('work/blink.jpg',np.vstack([np.hstack(tiles[:6]),np.hstack(tiles[6:]+[np.zeros_like(tiles[0])]*(12-len(tiles)))]))
