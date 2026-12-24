import sys,time; sys.path.insert(0,'.')
from alib import *; import alib; from sched import *
scale,spp,fr=float(sys.argv[1]),int(sys.argv[2]),sys.argv[3]; out=sys.argv[4]; W,H=1080,1920; reset(W,H,scale,spp); S=lib.S; setup_fast(spp)
if len(sys.argv)>5: S.render.threads_mode='FIXED'; S.render.threads=int(sys.argv[5])
world((.10,.12,.55),(.62,.26,.34),.75); wbg=S.world.node_tree.nodes['Background'].inputs[1]
cam=Cam((0,-13.5,7.6),(0,6,4.6),49,W,H,3.2,17); bg=backdrop(cam,D+'/sky/0000.jpg'); bimg=[n for n in bg.data.materials[0].node_tree.nodes if n.type=='TEX_IMAGE'][0].image; cm=CamMove(cam,bg)
Ls=[(area((-9,-10,16),(0,4,3),7,1300,(1,.90,.76)),1300),(area((12,-4,9),(0,6,3),5,1100,(1,.62,.70)),1100),(area((-12,14,10),(0,8,4),6,1500,(.35,.5,1)),1500),(area((0,20,16),(0,8,3),8,1200,(1,.7,.35)),1200)]
P=[(3.0,40,14.5),(7.0,31,11.6),(1.5,22.5,8.6),(-5.6,15.5,5.7),(-3.6,8.6,3.5),(2.7,4.2,1.9),(3.2,-1.2,.35),(-1.2,-5.4,-1.0),(-5.4,-10,-2.4)]
sl=Slide(P,half=2.2); sle,_=chase_slide(sl,.8)
for t in (.30,.42,.55,.66):
    p,_,_,N=sl.pos(t)
    for q in range(14):
        c=bpy.data.meshes.new('p'); bm=bmesh.new(); bmesh.ops.create_cone(bm,segments=28,radius1=.2,radius2=.2,depth=.7,cap_ends=True); bm.to_mesh(c); bm.free(); c.polygons.foreach_set('use_smooth',[True]*len(c.polygons)); c.materials.append(mat('in2',(1,.80,.55),.14) if q%2 else mat('out',RED,.2)); o=bpy.data.objects.new('p',c); o.location=(p.x,p.y,p.z-.6-q*.7); S.collection.objects.link(o)
R_=mat('tr',(.80,.015,.02),.13); Y_=mat('ty',(1,.50,.02),.13); B_=mat('tb',(.02,.12,.75),.13); W_=mat('tw',(1,.90,.78),.13); K_=mat('tp',(1,.12,.38),.13); T_=mat('tt',(0,.48,.50),.13)
def rd(t,*a,**k): r=Rider(cam,sl,*a,**k); r.t0=t; r.ph=len(rs)*1.3; rs.append(r)
rs=[]
rd(.878,'ballett',4.5,.975,.38,[K_,W_],R=1.16,tilt=8); rd(.765,'prinz',4.5,.90,.55,[B_,W_],R=1.06,ay=.72,tilt=-7); rd(.675,'prinzessin',4.4,.64,.47,[Y_,W_],R=1.06,tilt=8); rd(.590,'elferrat',4.7,.62,.38,[R_,W_],R=1.08,tilt=-6)
rd(.505,'garde',4.9,.62,.5,[B_,Y_],R=1.12,tilt=6); rd(.420,'ebbelwoi',5.0,.62,.48,[T_,W_],R=1.16,tilt=-5,flip=True); rd(.335,'weste',5.2,.54,.45,[R_,Y_],R=1.12,tilt=6)
rd(1.06,'joerg',4.8,.66,.58,[R_,W_],R=1.16,tilt=-5); rd(1.17,'lutz',4.7,.64,.45,[Y_,B_],R=1.12,tilt=6); rd(1.29,'weste',4.8,.56,.45,[K_,W_],R=1.08,tilt=-5); rd(1.41,'ebbelwoi',4.8,.62,.48,[T_,Y_],R=1.16,tilt=5)
L1=asign(cam,'Guten',440,372,268,15,rot=6,wob=1.6,yaw=8); L2=asign(cam,'Rutsch!',560,588,268,14.6,rot=6,wob=1.6,yaw=8)
SY=[(L,0 if i<2 else 1) for i,L in enumerate(L1)]+[(L,2 if i<3 else 3) for i,L in enumerate(L2)]     # Gu-ten-Rut-sch!
(O,ax,Lr),ob=link_new(lambda:rocket(cam,205,1040,12,330,62,[mat('out',RED,.2),mat('in2',(1,.86,.70),.14),B_])); rk=Grp(ob,O); sp=Sparks(); ka=ABear(cam,'kasper',1,.5,.66); kA=cam.at(215,1010,11.25)
duo=[ABear(cam,'showbaer',1,.5,1),ABear(cam,'showbaerin',1,.5,1)]; dA=[(815,1960,7.4,560,.66),(985,1970,7.0,545,.66)]
AP=(430,1235); _,ob=link_new(lambda:arrow(cam,*AP,13.2,270,96,-10,B_,.045)); arr=Letter(ob,cam.at(*AP,13)); arrL=asign(cam,'2027',AP[0]-12,AP[1]+2,104,12.9,rot=-10,gap=.17,bulb=.034)
for L in arrL: L.p=arr.p
cf=[mat('c1',(1,.55,.06),.25,.6),mat('c2',(.85,.02,.03),.3),mat('c3',(.05,.22,.95),.3),mat('c4',(1,.9,.8),.3),mat('c5',(1,.15,.45),.3),mat('c6',(0,.65,.62),.3)]
C1=Confetti(cam,560,cf,3); C2=Confetti(cam,30,cf,8,box=((0,1080),(-60,1980),(6,11)),size=.10,side=True)
TICK=(.5,1.0,1.5,2.0); D0=1.41-.32; SET=10.4
def Dt(t):
    if t<=DROP: return D0+(DROP-t)*.02
    p=clamp((t-DROP)/(SET-DROP)); return D0*(1-p)**1.55 - .0035*max(0,t-SET+1.2)
def update(f):
    t=f/FPS; bt=(t-DROP)/.5; ch=int(math.floor(bt*2)); hop=abs(math.sin(math.pi*bt)); on=t>=DROP; fl=min(flash(t),2.5); hit=t-HIT
    bimg.filepath=f'{D}/sky/{min(f,NR-1):04d}.jpg'; bimg.reload()
    amb=.17+.83*smooth((t-DROP+.04)/.10); 
    for i,(o,e) in enumerate(Ls): o.data.energy=e*amb*(1+(.10+.22*(i>1))*fl)
    wbg.default_value=.75*(.30+.70*smooth((t-DROP+.04)/.10))
    # camera: creep in, kick on the drop, float, settle on the poster view
    k=1-eout((t-0)/2.4,2); kick=math.exp(-max(0,t-DROP)*4)*on; kh=math.exp(-max(0,hit)*4)*(hit>=0); w=smooth((t-DROP)/1.5)*(1-smooth((t-10.6)/1.6))
    cm.set(dx=w*.42*math.sin((t-DROP)*.8),dy=-.35*k+w*.16*math.sin((t-DROP)*1.1),dz=1.6*k-.9*kick-.5*kh+w*(-.35-.25*math.sin((t-DROP)*.55)),yaw=w*.018*math.sin((t-DROP)*.8),roll=.012*kick*math.sin(t*40)+w*.006*math.sin(t*1.3))
    for i,(L,s) in enumerate(SY):
        a=t-TICK[s]; j=i if i<5 else i-5
        if not on: light(L,0.02 if a<0 else (3.6 if a>.10 or int(a*24)%2==0 else .6)*(.55+.45*math.exp(-max(a,0)*2)+.2)); q=.16*math.exp(-max(a,0)*7)*math.cos(a*22) if a>=0 else 0; L.set(cam,sx=1+q,sy=1+q,rot=.0)
        else:
            u=t-DROP-j*.035; q=.26*math.exp(-u*5)*math.cos(u*17) if u>0 else .1; h2=hit-j*.03; q+=.18*math.exp(-h2*5)*math.cos(h2*17) if h2>0 else 0
            wv=math.sin(math.pi*(bt-j*.22)); light(L,3.5+1.2*fl*.4,ch if t<HIT+.6 else None); L.set(cam,dy=.05*wv,sx=1+q-.012*wv,sy=1+q+.02*wv,rot=.018*math.sin(math.pi*bt/2+j*.7))
    for q,e in enumerate(sle): e.default_value=(.8 if not on else 2.6)*(1.5 if (ch-q)%3==0 else .55) if t<HIT+.6 else 2.8
    d=Dt(t)
    for r in rs:
        s=r.t0-d; pr=cam.px(spos(sl,s)[0]) if s<1.12 else (0,9999,1)
        if s<.02 or pr[2]<2.0 or pr[1]>H+620: r.hide(True); continue
        fast=clamp((SET-t)/3); wa=(.24*math.sin(math.pi*2*bt/2+r.ph))*(1 if r.b.name!='ballett' else .55); jump=.55*max(0,math.sin(math.pi*clamp(hit/.5)))*(hit>0)
        r.pose(s,t,bt+r.ph*.3,wave=wa,wave2=.22*math.sin(math.pi*bt+r.ph),spin=t*(.5+1.1*fast)*(-1)**int(r.ph*2)+r.ph,extra=1-fast,lift=jump*.35+.05*fast*math.sin(t*9+r.ph))
    # rocket + Kasper: ignition on tick 1, arrives with the drop
    g=clamp((t-.45)/2.05); dist=17*(1-eout(g,2.2))+(-.9*math.exp(-max(0,t-DROP)*3.2)*math.sin(max(0,t-DROP)*9) if on else 0); of=-Vector(ax)*dist+cam.up*(.10*math.sin(t*3.1)+.05*hop)+cam.right*.07*math.sin(t*2.3)
    rk.pose(of,rot=.05*math.sin(t*2.7),axis=cam.fwd); sp.pose(cam,Vector(O)+of,ax,Lr,t,1.25 if t<DROP+.4 else 1); ka.pose(kA+of*(11.25/12),cam.size(330*1.12,11.2),tilt=-8+4*math.sin(t*3.3),sway=.04*math.sin(math.pi*bt),wave=.32*math.sin(math.pi*2*bt),wave2=.25*math.sin(math.pi*bt))
    for i,(b,(x,y,dd,h,_)) in enumerate(zip(duo,dA)):
        a=(t-(9.0+i*.5))/.55
        if a<=0: b.hide(True); continue
        pr=back(a,2.0); jh=.9*max(0,math.sin(math.pi*clamp(hit/.5)))*(hit>0)
        b.pose(cam.at(x+10*math.sin(math.pi*bt/2+i),y+(1-pr)*680-70*jh-10*hop,dd),cam.size(h,dd),tilt=(4.5*math.sin(math.pi*bt/2+i*.4)),sway=.05*math.sin(math.pi*bt/2+i*.4),sq=.03*(1-hop)-.015+(.10*(1-clamp(a))),wave=.25*math.sin(math.pi*bt),blink=b.blinks(t))
    a=(t-4.5)/.5; e=elastic(a*1.1) if a>0 else 0; rt=.06*math.sin(math.pi*bt/2); arr.set(cam,sx=e,rot=(1-min(1,e))*1.5+rt)
    for i,L in enumerate(arrL): light(L,3.4,ch if t<HIT+.6 else None); L.set(cam,sx=e,rot=(1-min(1,e))*1.5+rt)
    C1.pose(t,DROP); C2.pose(t,DROP+.05)
if __name__=='__main__':
    for f in frames(fr,NR):
        q=f'{out}/{f:04d}.png'
        if os.path.exists(q): continue
        t0=time.time(); update(f); render(q); print('F',f,round(time.time()-t0,1),flush=True)
