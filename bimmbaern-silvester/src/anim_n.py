import sys,time; sys.path.insert(0,'.')
from alib import *; import plate
scale,spp,fr,out=float(sys.argv[1]),int(sys.argv[2]),sys.argv[3],sys.argv[4]; W,H=1080,1920; reset(W,H,scale,spp); S=lib.S; setup_fast(spp)
if len(sys.argv)>5: S.render.threads_mode='FIXED'; S.render.threads=int(sys.argv[5])
BEAT=60/115; T0=.49; TN=14.25; NN=int(TN*24); K=lambda k:T0+k*BEAT; HITN=K(24)
if not os.path.exists(D+'/work/dawn_a.png'): plate.dawn(W,H,540,1010).save(D+'/work/dawn_a.png')
world((.30,.50,1.0),(1,.62,.42),1.0); cam=Cam((0,-14,6.2),(0,6,4.35),50,W,H,4,19); bg=backdrop(cam,D+'/work/dawn_a.png'); cm=CamMove(cam,bg)
area((-9,-10,15),(0,4,3),7,1080,(1,.93,.82)); area((11,-5,10),(0,6,3),5,700,(1,.80,.80)); area((0,16,13),(0,5,4),9,1500,(1,.72,.36)); area((-13,8,9),(0,5,4),6,900,(.55,.70,1))
dy=968; dh=540; r=50; Dd=19; xs=(132,398,668,930); spec=[('2',xs[0],dy,216,dh,r),('0',xs[1],dy-6,338,dh+26,r-4),('2',xs[2],dy,216,dh,r),('7',xs[3],dy,254,dh,r)]
foil=mat('foil',(1,.55,.13),.11,1,.3); dg=[]
for i,q in enumerate(spec): _,ob=link_new(lambda:digits(cam,[q],Dd,foil)); dg.append(Letter(ob,cam.at(xs[i],dy+dh/2,Dd)))
hx,hy,hz=cam.at(xs[1],dy+70,Dd); f1=cam.at(470,dy+330,14.6); f2=cam.at(560,dy+520,11.5)
sl,so=link_new(lambda:Slide([(hx+7,hy+24,hz+9.5),(hx+4.6,hy+13,hz+5.6),(hx+1.2,hy+5,hz+2.0),(hx,hy,hz-.15),tuple(f1),tuple(f2)],half=1.12,bank=.3)); sle,slo=chase_slide(sl,.6,.06)
sm=[o for o in so if o.type=='MESH'][0]; sr=[o for o in so if o.type=='CURVE']; n=sl.n; v0=np.empty(len(sm.data.vertices)*3,np.float32); sm.data.vertices.foreach_get('co',v0); v0=v0.reshape(n,-1,3); r0=[np.array([p.co for p in o.data.splines[0].points],np.float32) for o in sr]; last=[None]
def reveal(t):    # slide rolls out from the back, through the 0, into the pit
    i=int(clamp(t)*(n-1)); 
    if i==last[0]: return
    last[0]=i; ix=np.minimum(np.arange(n),i); sm.data.vertices.foreach_set('co',v0[ix].ravel()); sm.data.update()
    for o,p in zip(sr,r0): o.data.splines[0].points.foreach_set('co',p[ix].ravel()); o.data.update_tag(); o.hide_render=i<2
    sm.hide_render=i<2
    for j,o in slo: o.hide_render=j>i
cR,cY,cB,cW,cP,cT=[mat('t'+str(i),c,.13) for i,c in enumerate([(.80,.015,.02),(1,.50,.02),(.02,.12,.75),(1,.90,.78),(1,.12,.38),(0,.48,.50)])]; bG=mat('bg',GOLD,.16,1)
zb=cam.at(540,dy+dh/2+4,Dd).z; hf=lambda x,y:-.10*max(0,2-y)+.10*math.sin(x*1.1+y); _,bo=link_new(lambda:balls((-10,10),(-7.5,9),zb-.85,.36,[cR,cY,cB,cW,cP,bG],2,hfun=hf)); bp=[(o,o.location.copy()) for o in bo]
FX=dict(prinz=.55,prinzessin=.5,lutz=.45,joerg=.6,elferrat=.4,garde=.52,weste=.47,ebbelwoi=.5,ballett=.3,showbaer=.5,showbaerin=.5,kasper=.45)
top=dy-dh/2; q=.79; fy=1868
hop3=[(ABear(cam,nm,1,FX[nm],1),x,y,h*q,i) for nm,x,y,h,i in (('garde',xs[0]+4,top+16,178,0),('weste',xs[2]-4,top+16,184,2),('kasper',xs[3]-10,top+14,214,3))]
# ride order: down the slide, splash, then up in their place
ST=[('lutz',80,fy-178,430,13,True),('joerg',1016,fy-200,430,13,True),('ebbelwoi',208,fy-94,500,11,False),('showbaer',748,fy-180,470,12.3,False),('showbaerin',884,fy-40,470,11,False),('prinzessin',384,fy+10,500,9.8,False),('prinz',656,fy+25,540,9.4,False)]
RT=dict(lutz=(.64,.45),joerg=(.66,.58),ebbelwoi=(.62,.48),showbaer=(.5,.5),showbaerin=(.5,.5),prinzessin=(.64,.47),prinz=(.72,.55)); CO=[[cY,cB],[cR,cW],[cT,cW],[cB,cW],[cP,cW],[cY,cW],[cB,cY]]
st=[]
for i,(nm,x,y,h,d,fl) in enumerate(ST):
    ri=Rider(cam,sl,nm,2.9,RT[nm][0],RT[nm][1],CO[i],R=.66,flip=fl,ph=i*1.7); st.append((ri,ABear(cam,nm,.72 if nm[:5]=='prinz' else 1,FX[nm],1,fl),x,y,h*1.12,d,K(6.8+i*1.1)))
EL=Rider(cam,sl,'elferrat',2.9,.62,.38,[cR,cW],R=.65,tilt=-6,ph=1); BA=Rider(cam,sl,'ballett',3.2,.975,.38,[cP,cW],R=.68,tilt=7,ph=2)
L1=asign(cam,'Frohes',425,318,224,15.5,rot=5,wob=1.6,yaw=6); L2=asign(cam,'Neues',640,474,224,15.1,rot=5,wob=1.6,yaw=6)
by=1712; bm_=mat('board',(.012,.06,.42),.45,0,.1); _,ob=link_new(lambda:board(cam,585,by,7.0,810,112,2,bm_,.03)); Bd=Letter(ob,cam.at(585,by,7.0)); BL=asign(cam,'von den Bimmbärn!',590,by-15,79,6.8,rot=2,gap=9,thick=.10,fat=.7)
cl=[link_new(lambda:cloud(cam,x,y*H,d,w,i))[1] for i,(x,y,d,w) in enumerate([(40,.42,40,420),(1040,.36,46,460),(860,.60,60,420),(200,.62,60,460),(560,.52,70,520)])]; cl=[Grp(o,(0,0,0)) for o in cl]
ball_=[Grp(link_new(lambda:balloon(cam,x,y*H,d,rr,m))[1],cam.at(x,y*H,d)) for x,y,d,rr,m in ((70,.33,24,44,cR),(1015,.27,26,40,cB),(985,.215,32,30,cP),(30,.24,30,30,cT))]
cf=[mat('c1',(1,.55,.06),.25,.6),mat('c2',(.85,.02,.03),.3),mat('c3',(.05,.22,.95),.3),mat('c4',(1,.95,.9),.3),mat('c5',(1,.15,.45),.3),mat('c6',(0,.65,.62),.3)]
C1=Confetti(cam,460,cf,5,box=((-80,1160),(-60,1700),(20.5,34))); C2=Confetti(cam,30,cf,9,box=((0,1080),(-60,1980),(6,11)),size=.10,side=True); C3=Confetti(cam,260,cf,12,box=((-80,1160),(-60,1980),(16.5,30)))
# splash balls: every ride ends with a fountain
rng=random.Random(4); mm=[]
for c in (cR,cY,cB,cW,cP,bG): b_=bmesh.new(); bmesh.ops.create_icosphere(b_,subdivisions=3,radius=.33); me=bpy.data.meshes.new('sb'); b_.to_mesh(me); b_.free(); me.polygons.foreach_set('use_smooth',[True]*len(me.polygons)); me.materials.append(c); mm.append(me)
def emit(t0,p,n,vx,vz): 
    for _ in range(n): o=bpy.data.objects.new('sb',rng.choice(mm)); S.collection.objects.link(o); a=rng.uniform(0,6.28); s=rng.uniform(.3,1)*vx; SP.append((o,t0+rng.uniform(0,.08),Vector(p),Vector((math.cos(a)*s,math.sin(a)*s*.6,rng.uniform(.6,1.1)*vz))))
SP=[]; end=Vector(sl.C[-1]); VR=.62; TS=.16
def rt(t,t0): u=t-t0; return TS+VR*u*(.75+.35*u)      # accelerating
def arrive(t0,s1):
    a,b=0,6
    for _ in range(40): m=(a+b)/2; a,b=(m,b) if TS+VR*m*(.75+.35*m)<s1 else (a,m)
    return t0+a
for i,(ri,b,x,y,h,d,t0) in enumerate(st): tx=arrive(t0,1.0)+.12; emit(tx,end+Vector((0,-.6,-.1)),12,2.6,6.0); ri.tx=tx; emit(tx+.62,cam.at(x,y-h*.45 if d<10.5 else y-h*.35,d+.2),7,1.8,4.6)
for k in range(4): emit(K(k)-.02,cam.at(xs[k],dy+dh/2+30,Dd-1.2),9,2.4,6.5)
for x in (150,540,930): emit(HITN,cam.at(x,1500,12.5),10,2.5,8.5)
def sp_ball(t):
    for o,t0,p,v in SP:
        a=t-t0; z=p+v*a+Vector((0,0,-9.5*a*a)); vis=a>0 and (z.z>p.z-1.2 or a<.2); o.hide_render=not vis
        if vis: o.location=z
hid=[False]
def ola(t,x): return sum(max(0,math.sin(math.pi*clamp((t-K(k)-x/1080*BEAT*1.6)/.42))) for k in (19,21.5))
def update(f):
    t=f/FPS; bt=(t-T0)/BEAT; hop=abs(math.sin(math.pi*bt)); ch=int(math.floor(bt*2)); hit=t-HITN; jh=max(0,math.sin(math.pi*clamp(hit/.55)))*(hit>0)
    w=smooth(t/2)*(1-smooth((t-11.5)/1.6)); kh=math.exp(-max(0,hit)*4)*(hit>=0); p0=1-eout(t/2.6,2); punch=sum(math.exp(-(t-K(k))*7) for k in range(4) if t>=K(k))
    cm.set(dx=w*.5*math.sin(t*.7),dy=-.15*p0+w*.18*math.sin(t*.9),dz=.9*p0-.35*punch-.5*kh-w*.25*(1-math.cos(t*.6)),yaw=w*.02*math.sin(t*.7),roll=.004*math.sin(t*1.2)*w)
    for i,L in enumerate(dg):
        a=t-K(i); ol=ola(t,xs[i])
        if a<=-.02: L.set(cam,sx=.001); continue
        e=elastic(a*1.9+.05); q=.020*math.sin(math.pi*bt+i)*(a>1); j=.065*jh; L.set(cam,sx=e*(1-q-j*.5),sy=e*(1+q+j+.05*ol)*(1+.25*math.exp(-a*6)),rot=.018*math.sin(math.pi*bt/2+i*1.3)*clamp(a-.8))
    reveal((t-K(5.6))/.8)
    for g_,e in enumerate(sle): e.default_value=2.6*(1.5 if (ch-g_)%3==0 else .5)
    # digit dancers drop in from above and land on the numerals
    for b,x,y,h,i in hop3:
        k0=K(4.0+{0:0,2:1,3:2}[i]); a=t-k0+.42
        if a<=0: b.hide(True); continue
        fall=max(0,1-a/.42); land=max(0,a-.42); yy=y-(1-(1-fall)**2)*0-(fall**1.0)*(2-fall)*900; sq=.30*math.exp(-land*7)*math.cos(land*20) if land>0 else -.12
        dgq=.020*math.sin(math.pi*bt+i)*(t>K(i)+1)+.065*jh; yy-=dh*dgq
        b.pose(cam.at(x,yy-(9*hop if land>.6 else 0)-(45*jh+30*ola(t,x))*(b.name!='weste'),Dd-.3),cam.size(h,Dd-.3),tilt=(6 if b.name=='kasper' else 0)+6*math.sin(math.pi*bt/2+i)*(land>.3),sway=.05*math.sin(math.pi*bt/2+i),sq=sq+.03*(1-hop)*(land>.6),wave=.35*math.sin(math.pi*bt),wave2=.3*math.sin(math.pi*bt+1),blink=b.blinks(t))
    for i,L in enumerate(L1+L2):
        j=i if i<6 else i-6; k0=K(4 if i<6 else 6)+j*.055; a=t-k0+.30
        if a<=0: L.set(cam,sx=.001); continue
        fall=max(0,1-a/.30); u=max(0,a-.30); sq=.30*math.exp(-u*6)*math.cos(u*19)*(u>0); h2=hit-j*.03; sq+=(.16*math.exp(-h2*5)*math.cos(h2*17) if h2>0 else 0); wv=math.sin(math.pi*(bt-j*.22))
        light(L,3.4,ch if hit<.6 else None); L.set(cam,dy=fall*(2-fall)*9+.05*wv*(u>.5)+.55*jh,sx=1+sq*.5,sy=1-sq*.8,rot=.018*math.sin(math.pi*bt/2+j*.7)+fall*.5*(-1)**i)
    for i,(ri,b,x,y,h,d,t0) in enumerate(st):
        if t<t0 or t>ri.tx+.9: ri.hide(True)
        else:
            s=rt(t,t0); over=max(0,t-(ri.tx-.12)); ri.pose(min(s,1.0),t,bt+i*.3,wave=.4*math.sin(t*14),wave2=.3*math.sin(t*11),spin=t*2.2*(-1)**i+i,extra=0,off=(Vector(sl.T[-1])*over*4.2+Vector((0,0,1.2*over-10*over*over))))
        a=(t-ri.tx-.62)/.45
        if a<=0: b.hide(True); continue
        e=back(a,2.4); b.pose(cam.at(x+8*math.sin(math.pi*bt/2+i*1.1),y+(1-e)*h*1.12-8*hop-(85+12*(i%3))*jh-75*ola(t,x),d),cam.size(h,d),tilt=3.5*math.sin(math.pi*bt/2+i*1.1),sway=.045*math.sin(math.pi*bt/2+i*1.1+.4),sq=.028*(1-hop)-.012-.10*(1-clamp(a)),wave=.26*math.sin(math.pi*bt+i),blink=b.blinks(t))
    for r_,t0,sf in ((BA,K(15.4),.77),(EL,K(16.6),.565)):
        if t<t0: r_.hide(True); continue
        u=clamp((t-t0)/1.15); s=TS+(sf-TS)*(1-(1-u)**2.2)+.012*math.sin(t*2)*u; r_.pose(s,t,bt+r_.ph,wave=.24*math.sin(math.pi*bt),wave2=.25*math.sin(math.pi*bt+1),spin=.3+t*.5+3*(1-u)**2,extra=u,lift=.30*jh+.22*ola(t,480))
    a=(t-K(12.5))/.5; e=back(a,2.2); y=(1-e)*2.6 if a>0 else 9; Bd.set(cam,dy=-y,rot=.010*math.sin(math.pi*bt/2),sx=1 if a>0 else .001)
    for i,L in enumerate(BL):
        u=t-K(13.2)-i*.03; q=.35*math.exp(-u*6)*math.cos(u*18) if u>0 else 0; L.set(cam,dy=-y+.018*math.sin(math.pi*(bt-i*.15)),sx=(1+q) if u>0 else .001,rot=.010*math.sin(math.pi*bt/2)); light(L,3.0)
    for i,g_ in enumerate(cl): g_.pose((.10*t*(1 if i%2 else -1),0,0))
    for i,g_ in enumerate(ball_): g_.pose((.25*math.sin(t*.9+i),0,-(TN-t)*.42*(1+.2*i)+.12*math.sin(t*1.7+i)))
    # screen position of the crest (sits left of the board)
    Mi=S.camera.matrix_world.inverted(); v=Mi@(cam.at(118,by,7.0)-cam.up*y); open(f'{out}/p{f:04d}.txt','w').write(f'{W/2+v.x/(-v.z*cam.k):.2f} {H/2-v.y/(-v.z*cam.k):.2f} {clamp((t-K(13))/.4):.3f}')
    # the pit wobbles on every beat
    for j,(o,l) in enumerate(bp): 
        if l.y<4: o.location=l+Vector((0,0,.05*math.sin(math.pi*2*bt+l.x*.9+l.y*1.3)+.35*jh*max(0,math.sin(j*2.4))))
    sp_ball(t); C1.pose(t,K(3)); C2.pose(t,K(3)); C3.pose(t,HITN)
if __name__=='__main__':
    for f in frames(fr,NN):
        q=f'{out}/{f:04d}.png'
        if os.path.exists(q): continue
        t0=time.time(); update(f); render(q); print('F',f,round(time.time()-t0,1),flush=True)
