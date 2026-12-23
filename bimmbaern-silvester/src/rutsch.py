import sys; sys.path.insert(0,'.')
from lib import *; import lib
import plate
F,scale,spp=sys.argv[1],float(sys.argv[2]),int(sys.argv[3]); TALL=F=='9x16'; W,H=1080,(1920 if TALL else 1350)
reset(W,H,scale,spp)
if TALL: B=[('gold',210,250,430,1),('pink2',900,200,420,1),('blue',560,120,330,.9),('teal',90,800,420,.9),('copper',985,760,480,.95),('pearl2',610,900,190,.8),('green',330,640,260,.6)]
else: B=[('gold',150,150,400,1),('pink2',955,140,400,1),('blue',560,70,300,.9),('teal',60,560,380,.9),('copper',1010,560,430,.95),('pearl2',520,600,170,.8)]
plate.night(W,H,.60 if TALL else .66,B).save(D+f'/work/night_{F}.png')
world((.10,.12,.55),(.62,.26,.34),.75)
if TALL: cam=Cam((0,-13.5,7.6),(0,6,4.6),49,W,H,3.2,17)
else: cam=Cam((0,-13.5,7.2),(0,6,3.15),50,W,H,3.2,17)
backdrop(cam,D+f'/work/night_{F}.png')
area((-9,-10,16),(0,4,3),7,1300,(1,.90,.76)); area((12,-4,9),(0,6,3),5,1100,(1,.62,.70)); area((-12,14,10),(0,8,4),6,1500,(.35,.5,1)); area((0,20,16),(0,8,3),8,1200,(1,.7,.35))
P=[(3.0,40,14.5),(7.0,31,11.6),(1.5,22.5,8.6),(-5.6,15.5,5.7),(-3.6,8.6,3.5),(2.7,4.2,1.9),(3.2,-1.2,.35),(-1.2,-5.4,-1.0),(-5.4,-10,-2.4)]
sl=Slide(P,half=1.95); sl.lights(.8)
for t in (.30,.42,.55,.66):      # candy-stripe pillars
    p,_,_,N=sl.pos(t); 
    for q in range(14):
        c=bpy.data.meshes.new('p'); import bmesh; bm=bmesh.new(); bmesh.ops.create_cone(bm,segments=28,radius1=.2,radius2=.2,depth=.7,cap_ends=True); bm.to_mesh(c); bm.free(); c.polygons.foreach_set('use_smooth',[True]*len(c.polygons)); c.materials.append(mat('in2',(1,.80,.55),.14) if q%2 else mat('out',RED,.2)); o=bpy.data.objects.new('p',c); o.location=(p.x,p.y,p.z-.6-q*.7); S=lib.S; S.collection.objects.link(o)
cfm=lambda i:[mat('c2',(.85,.02,.03),.3),mat('c1',(1,.55,.06),.25,.6),mat('c5',(1,.15,.45),.3)][i%3]
R_=mat('tr',(.80,.015,.02),.13); Y_=mat('ty',(1,.50,.02),.13); B_=mat('tb',(.02,.12,.75),.13); W_=mat('tw',(1,.90,.78),.13); K_=mat('tp',(1,.12,.38),.13); T_=mat('tt',(0,.48,.50),.13)
if TALL:
    rider(cam,sl,.878,'ballett',4.5,.975,.38,x=-.25,tilt=8,cols=[K_,W_],R=1.45,twist=.3)
    ts=(.765,.675,.590,.505,.420,.335)
else:
    rider(cam,sl,.894,'ballett',4.5,.975,.38,x=-.25,tilt=8,cols=[K_,W_],R=1.45,twist=.3)
    ts=(.765,.675,.590,.512,.446,.345)
rider(cam,sl,ts[0],'prinz',4.5,.90,.55,ay=.72,x=.25,tilt=-7,cols=[B_,W_],R=1.32)
rider(cam,sl,ts[1],'prinzessin',4.4,.64,.47,x=-.2,tilt=8,cols=[Y_,W_],R=1.32,twist=.2)
rider(cam,sl,ts[2],'elferrat',4.7,.62,.38,x=0,tilt=-6,cols=[R_,W_],R=1.35)
rider(cam,sl,ts[3],'garde',4.9,.62,.5,x=0,tilt=6,cols=[B_,Y_],R=1.4)
rider(cam,sl,ts[4],'ebbelwoi',5.0,.62,.48,x=0,tilt=-5,flip=True,cols=[T_,W_],R=1.45)
rider(cam,sl,ts[5],'weste',5.2,.54,.45,x=0,tilt=6,cols=[R_,Y_],R=1.4)
if TALL:
    sign(cam,'Guten',440,372,268,15,rot=6,wob=1.6,yaw=8); sign(cam,'Rutsch!',560,588,268,14.6,rot=6,wob=1.6,yaw=8)
    rk=(205,1040,12,330,62); duo=[('showbaer',815,1960,7.4,560),('showbaerin',985,1970,7.0,545)]
else:
    sign(cam,'Guten',385,164,248,15,rot=5,wob=1.6,yaw=8); sign(cam,'Rutsch!',588,346,248,14.6,rot=5,wob=1.6,yaw=8)
    rk=(185,700,12,290,62); duo=[('showbaer',820,1395,7.4,510),('showbaerin',985,1405,7.0,500)]
O,ax,Lr=rocket(cam,*rk,[mat('out',RED,.2),mat('in2',(1,.86,.70),.14),mat('tb',(.02,.12,.75),.13)]); sparks(cam,O,ax,Lr)
bear(cam,'kasper',cam.at(rk[0]+10,rk[1]-30,rk[2]-.75),cam.size(rk[3]*1.12,11.2),1,.50,.66,tilt=-8)
for n_,x_,y_,d_,c_ in duo: bear(cam,n_,cam.at(x_,y_,d_),cam.size(c_,d_),1,.5,.66,flip=False)
ay=(430,1235) if TALL else (405,822)
arrow(cam,*ay,13.2,270,96,-10,mat('tb',(.02,.12,.75),.13),.045); sign(cam,'2027',ay[0]-12,ay[1]+2,104,12.9,rot=-10,gap=.17,bulb=.034)
for q in ((985,520,20,60),(330,560,24,100)): streamer(cam,q[0],q[1]*(1.3 if TALL else 1),q[2],5,.5,3.4,cfm(q[0]),q[3],q[0])
cf=[mat('c1',(1,.55,.06),.25,.6),mat('c2',(.85,.02,.03),.3),mat('c3',(.05,.22,.95),.3),mat('c4',(1,.9,.8),.3),mat('c5',(1,.15,.45),.3),mat('c6',(0,.65,.62),.3)]
confetti(cam,420 if TALL else 330,((-60,W+60),(-40,H+40),(9,34)),.15,cf,3,lambda x,y,d:(d<17 and y>H*.42 and 60<x<1040) or (d<30 and 120<x<960 and H*(.35 if TALL else .29)<y<H*(.56 if TALL else .53)))
confetti(cam,42,((-40,W+40),(-40,H+40),(3.4,6)),.10,cf,8,lambda x,y,d:150<x<960 or y<H*.36)
render(D+f'/work/r1_{F}.png'); lib.S.view_settings.view_transform='Standard'
