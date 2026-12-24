import sys; sys.path.insert(0,'.')
from lib import *; import lib, plate
F,scale,spp=sys.argv[1],float(sys.argv[2]),int(sys.argv[3]); TALL=F=='9x16'; W,H=1080,(1920 if TALL else 1350)
reset(W,H,scale,spp)
plate.dawn(W,H,540,1010 if TALL else 700).save(D+f'/work/dawn_{F}.png')
world((.30,.50,1.0),(1,.62,.42),1.0)
cam=Cam((0,-14,6.2),(0,6,4.35 if TALL else 3.3),50,W,H,4,19)
backdrop(cam,D+f'/work/dawn_{F}.png')
area((-9,-10,15),(0,4,3),7,1080,(1,.93,.82)); area((11,-5,10),(0,6,3),5,700,(1,.80,.80)); area((0,16,13),(0,5,4),9,1500,(1,.72,.36)); area((-13,8,9),(0,5,4),6,900,(.55,.70,1))
dy=968 if TALL else 608; dh=540 if TALL else 436; r=56 if TALL else 48; Dd=19
xs=(132,398,668,930); spec=[('2',xs[0],dy,216,dh,r-6),('0',xs[1],dy-6,338,dh+26,r-10),('2',xs[2],dy,216,dh,r-6),('7',xs[3],dy,254,dh,r)]
digits(cam,spec,Dd,mat('foil',(1,.55,.13),.11,1,.3))
hole=cam.at(xs[1],dy+(70 if TALL else 48),Dd); hx,hy,hz=hole
f1=cam.at(470 if TALL else 480,dy+(330 if TALL else 268),14.6); f2=cam.at(560,dy+(520 if TALL else 420),11.5)
sl=Slide([(hx+7,hy+24,hz+9.5),(hx+4.6,hy+13,hz+5.6),(hx+1.2,hy+5,hz+2.0),(hx,hy,hz-.15),tuple(f1),tuple(f2)],half=1.12,bank=.3); sl.lights(.6,r=.06)
cR,cY,cB,cW,cP,cT=[mat('t'+str(i),c,.13) for i,c in enumerate([(.80,.015,.02),(1,.50,.02),(.02,.12,.75),(1,.90,.78),(1,.12,.38),(0,.48,.50)])]
rider(cam,sl,.565,'elferrat',2.9,.62,.38,tilt=-6,cols=[cR,cW],R=.65)
rider(cam,sl,.77,'ballett',3.2,.975,.38,tilt=7,cols=[cP,cW],R=.68,twist=.3)
zb=cam.at(540,dy+dh/2+4,Dd).z
balls((-10,10),(-7.5,9),zb-(.85 if TALL else .32),.36,[cR,cY,cB,cW,cP,mat('bg',GOLD,.16,1)],2,hfun=lambda x,y:-.10*max(0,2-y)+.10*math.sin(x*1.1+y))
def stand(n,px,py,hp,d=Dd-.3,flip=False,tilt=0,cut=1): bear(cam,n,cam.at(px,py,d),cam.size(hp,d),cut,FX[n],1,flip,tilt)
FX=dict(prinz=.55,prinzessin=.5,lutz=.45,joerg=.6,elferrat=.4,garde=.52,weste=.47,ebbelwoi=.5,ballett=.3,showbaer=.5,showbaerin=.5,kasper=.45)
top=dy-dh/2
q=.79 if TALL else 1
stand('garde',xs[0]+4,top+16,178*q); stand('weste',xs[2]-4,top+16,184*q); stand('kasper',xs[3]-10,top+14,214*q,tilt=6)
fy=1352 if not TALL else 1868
T_=(lambda a,b:a if TALL else b)
for n,px,py,hp,d,fl in ([('lutz',T_(80,92),fy-T_(178,150),430,13,True),('joerg',T_(1016,1000),fy-T_(200,165),430,13,True),('ebbelwoi',T_(208,236),fy-T_(94,40),500,11,False),('showbaer',T_(748,712),fy-T_(180,130),470,12.3,False),('showbaerin',T_(884,850),fy-40,470,11,False),('prinzessin',384 if TALL else 392,fy+10,500,9.8,False),('prinz',656 if TALL else 618,fy+25,540,9.4,False)]):
    stand(n,px,py,hp*(1.12 if TALL else 1),d,fl,cut=(.72 if TALL else .80) if n[:5]=='prinz' else 1)
bm_=mat('tb',(.02,.12,.75),.13)
bm_=mat('board',(.012,.06,.42),.45,0,.1)
if TALL: sign(cam,'Frohes',425,318,224,15.5,rot=5,wob=1.6,yaw=6); sign(cam,'Neues',640,474,224,15.1,rot=5,wob=1.6,yaw=6)
else: sign(cam,'Frohes Neues',545,118,170,15.5,rot=4,wob=1.6,arc=4)
by=1712 if TALL else 1262
board(cam,585,by,7.0,810,112,2,bm_,.03); sign(cam,'von den Bimmbärn!',590,by-15,79,6.8,rot=2,gap=9,thick=.10,fat=.7)
for i,(x,y,d,w) in enumerate([(40,.42,40,420),(1040,.36,46,460),(860,.60,60,420),(200,.62,60,460),(560,.52,70,520)]): cloud(cam,x,y*H,d,w,i)
for x,y,d,rr,m in ((70,.33,24,44,cR),(1015,.27,26,40,cB),(985,.215,32,30,cP),(30,.24,30,30,cT)): balloon(cam,x,y*H,d,rr,m)
cf=[mat('c1',(1,.55,.06),.25,.6),mat('c2',(.85,.02,.03),.3),mat('c3',(.05,.22,.95),.3),mat('c4',(1,.95,.9),.3),mat('c5',(1,.15,.45),.3),mat('c6',(0,.65,.62),.3)]
confetti(cam,380 if TALL else 300,((-60,W+60),(-40,H*.75),(10,34)),.15,cf,5,lambda x,y,d:d<20 and (y>H*.32 or (top-215*q<y<top+20 and min(abs(x-xs[0]),abs(x-xs[2]),abs(x-xs[3]))<95)))
confetti(cam,36,((-40,W+40),(-40,H+40),(3.4,6)),.10,cf,9,lambda x,y,d:130<x<960 or y>H*.6)
clipcheck(); render(D+f'/work/n1_{F}.png')
