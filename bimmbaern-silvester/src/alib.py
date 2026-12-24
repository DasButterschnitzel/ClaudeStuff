import cv2
from lib import *; import lib, bmesh
FPS=24
def clamp(x,a=0,b=1): return max(a,min(b,x))
def smooth(x): x=clamp(x); return x*x*(3-2*x)
def eout(x,p=3): return 1-(1-clamp(x))**p
def back(x,s=1.9): x=clamp(x)-1; return 1+x*x*((s+1)*x+s)
def elastic(x):
    if x<=0: return 0
    if x>=1.6: return 1
    return 1-math.exp(-6*x)*math.cos(11*x)
def link_new(fn):
    a=set(lib.S.objects); r=fn(); bpy.context.view_layer.update(); return r,[o for o in lib.S.objects if o not in a]
class Grp:
    def __init__(s,objs,pivot): s.o=[(o,o.matrix_world.copy()) for o in objs]; s.p=Vector(pivot); s.last=None
    def pose(s,off=(0,0,0),rot=None,sc=1,axis=None):
        sc=max(sc,1e-4); M=Matrix.Translation(s.p+Vector(off))@(Matrix.Rotation(rot,4,axis) if rot else Matrix.Identity(4))
        M=M@(Matrix.Diagonal((*sc,1)) if isinstance(sc,tuple) else Matrix.Scale(sc,4))@Matrix.Translation(-s.p)
        for o,m in s.o: o.matrix_world=M@m
        h=not isinstance(sc,tuple) and sc<.01
        if h!=s.last:
            for o,_ in s.o: o.hide_render=h
            s.last=h
def pose_basis(cam,sx,sy,rot=0):   # scale/rotate in camera plane
    R=cam.R.to_4x4(); return R@Matrix.Rotation(rot,4,'Z')@Matrix.Diagonal((sx,sy,1,1))@R.inverted()
class Letter(Grp):
    def set(s,cam,dx=0,dy=0,sx=1,sy=None,rot=0):
        sy=sx if sy is None else sy; sx,sy=max(sx,1e-3),max(sy,1e-3); M=Matrix.Translation(s.p+cam.right*dx+cam.up*dy)@pose_basis(cam,sx,sy,rot)@Matrix.Translation(-s.p)
        for o,m in s.o: o.matrix_world=M@m
        h=sx<.01
        if h!=s.last:
            for o,_ in s.o: o.hide_render=h
            s.last=h
def bmat(name,col=(1,.86,.60)): m=mat(name,col,.3,0,0,3.2); return m.node_tree.nodes['Principled BSDF'].inputs['Emission Strength']
_n=[0]
def asign(cam,txt,cx,cy,em,depth,rot=0,wob=0,gap=.135,bulb=.030,yaw=0,thick=.16,fat=1,arc=0):
    """like lib.sign, but returns one Letter per glyph, each with 3 chase circuits"""
    face=mat('face',(1,.47,.018),.42,0,.12,.36); shell=mat('shell',(.60,.006,.016),.28,0,.35); rim=mat('rim',GOLD,.18,1)
    k=cam.size(em,depth); O=cam.at(cx,cy,depth); g,wd=layout(txt); out=[]
    base=Matrix.Translation(O)@(cam.R@Matrix.Rotation(math.radians(rot),3,'Z')@Matrix.Rotation(math.radians(yaw),3,'Y')).to_4x4()@Matrix.Scale(k,4); cnt=0
    for i,(ch,x) in enumerate(g):
        if ch==' ': continue
        u=(x+.25-wd/2)/(wd/2); a=math.radians(-arc*u+(wob*(-1)**i)); ob=[]
        M=base@Matrix.Translation((x-wd/2+.25,.0+(.018*wob*(-1)**i if wob else 0)-(math.sin(math.radians(abs(arc)))*(u*u)*wd*.25),i*.004))@Matrix.Rotation(a,4,'Z')@Matrix.Translation((-.25,-.25,0))
        for c2,dx,dy in [(ch if ch!='ä' else 'a',0,0)]+([('.',.10,.585),('.',.335,.60)] if ch=='ä' else []):
            for off,ext,bev,m,z in ((.040*fat,thick,.020,shell,-thick*.55),(.022*fat,.02,.014,rim,thick*.50),(-.008,.03,.016,face,thick*.62)):
                o=glyph(c2,off,ext,bev,m); o.matrix_world=M@Matrix.Translation((dx,dy,z)); ob.append(o)
        ems=[]; mes=[]; _n[0]+=1
        for q in range(3):
            nm=f'bl{_n[0]}_{q}'; ems.append(bmat(nm)); me=bpy.data.meshes.new('b'); bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=2,radius=bulb*k); bm.to_mesh(me); bm.free(); me.polygons.foreach_set('use_smooth',[True]*len(me.polygons)); me.materials.append(lib._m[nm][0]); mes.append(me)
        for p in bulbs('a' if ch=='ä' else ch,gap):
            o=bpy.data.objects.new('b',mes[cnt%3]); cnt+=1; o.matrix_world=Matrix.Translation(M@Vector((p[0],p[1],thick*.62+.048))); lib.S.collection.objects.link(o); ob.append(o)
        L=Letter(ob,M@Vector((.25,.25,0))); L.em=ems; L.ch=ch; out.append(L)
    return out
def light(L,v,chase=None,depth=.45):
    for q,e in enumerate(L.em): e.default_value=v*(1 if chase is None else (1-depth+depth*1.6*(1 if (chase+q)%3==0 else .35)))
WAVE=dict(ballett=[((.64,.42),(.60,-.8),(.60,1.1,-.1,.46),.7),((.60,.60),(.9,.15),(.62,1.1,.50,.75),.55)],ebbelwoi=[((.86,.44),(.2,-1),(.78,1.1,.2,.50),1)],elferrat=[((.70,.52),(.9,-.5),(.70,1.1,.28,.62),1)],
    joerg=[((.24,.50),(-.9,-.6),(-.1,.26,.28,.60),.8)],lutz=[((.72,.52),(.55,-.9),(.70,1.1,.22,.58),1)],prinz=[((.24,.46),(-.4,-1),(-.1,.29,.18,.50),1)],kasper=[((.30,.42),(-.45,-1),(-.1,.32,-.1,.42),.7),((.72,.55),(.8,.6),(.74,1.1,.50,.70),.8)],
    showbaer=[((.92,.42),(-.3,-1),(.72,1.1,.2,.46),.35)],showbaerin=[((.12,.47),(.3,-1),(-.1,.28,.22,.50),.35)],prinzessin=[((.70,.46),(1,.2),(.72,1.1,.40,.62),.35)])
class ABear:
    N=26
    def __init__(s,cam,name,cut=1.,ax=.5,ay=1.,flip=False):
        s.cam=cam; s.name=name; s.cut=cut; s.ax=ax; s.ay=ay; s.flip=flip; w0,h0=Image.open(f'{D}/tex/{name}.png').size; s.asp=w0/h0; n=s.N
        gu,gv=np.meshgrid(np.linspace(0,1,n+1),np.linspace(0,cut,n+1)); s.u=gu.ravel(); s.v=gv.ravel(); f=[(j*(n+1)+i,(j+1)*(n+1)+i,(j+1)*(n+1)+i+1,j*(n+1)+i+1) for j in range(n) for i in range(n)]
        s.m=[img_mat(f'{D}/tex/{name}.png')]; b=f'{D}/tex/{name}_b.png'; s.m.append(img_mat(b) if os.path.exists(b) else s.m[0])
        s.ob=mesh('bear_'+name,np.zeros((len(s.u),3)),f,s.m,smooth=False,uv=list(zip(s.u,1-s.v))); s.W=[]; s.bl=None; s.hid=None
        for (px,py),(dx,dy),(u0,u1,v0,v1),g in WAVE.get(name,[]):
            l=math.hypot(dx,dy); t=((s.u-px)*s.asp*dx+(s.v-py)*dy)/l; sm=lambda z:np.clip(z,0,1)**2*(3-2*np.clip(z,0,1))
            w=sm(t/.12+.1)*sm((s.u-u0)/.05+.5)*sm((u1-s.u)/.05+.5)*sm((s.v-v0)/.05+.5)*sm((v1-s.v)/.05+.5); s.W.append((px,py,w*g))
        s.eyes=random.Random(name).uniform(0,3)
    def hide(s,h):
        if h!=s.hid: s.ob.hide_render=h; s.hid=h
    def pose(s,A,h,tilt=0,sway=0,sq=0,wave=0,wave2=None,blink=False,shade=1):
        s.hide(False); u=s.u.copy(); v=s.v.copy()
        for i,(px,py,w) in enumerate(s.W):
            a=(wave if i==0 or wave2 is None else wave2)*w; dx=(u-px)*s.asp; dy=v-py; c,sn=np.cos(a),np.sin(a); u=px+(dx*c-dy*sn)/s.asp; v=py+dx*sn+dy*c
        x=(u-s.ax)*s.asp; y=(s.ay-v)            # y up, metres of bear height
        x=x*(1+sq*.6)+sway*np.sign(1)*np.clip(y,0,2)**1.4; y=y*(1-sq)
        if s.flip: x=-x
        a=math.radians(tilt); r=np.array(s.cam.right)*math.cos(a)+np.array(s.cam.up)*math.sin(a); q=np.array(s.cam.up)*math.cos(a)-np.array(s.cam.right)*math.sin(a)
        P=np.array(A)+(x*h)[:,None]*r+(y*h)[:,None]*q; me=s.ob.data; me.vertices.foreach_set('co',P.astype(np.float32).ravel())
        if blink!=s.bl: me.polygons.foreach_set('material_index',[int(blink)]*len(me.polygons)); s.bl=blink
        me.update()
    def blinks(s,t): p=(t+s.eyes)%2.7; return p<.13
def spos(sl,t,x=0,up=0):
    f=t*(sl.n-1); i=int(clamp(math.floor(f),0,sl.n-2)); u=f-i; uu=clamp(u); L=lambda A:A[i]*(1-uu)+A[i+1]*uu
    c=L(sl.C)
    if u!=uu: c=c+(sl.C[i+1]-sl.C[i])*(u-uu)
    T,R,N=[Vector(L(A)).normalized() for A in (sl.T,sl.R,sl.N)]; return Vector(c)+R*x+N*up,T,R,N
def trough_lift(sl,V,t,N,gap=.09):
    # smallest move along N that frees every ring point from the half-pipe (walls, floor and rails)
    if not hasattr(sl,'F'):
        g=np.linspace(0,sl.n-1,(sl.n-1)*4+1); I=lambda A:np.stack([np.interp(g,np.arange(sl.n),A[:,c]) for c in range(3)],1); sl.F=(I(sl.C),I(sl.T),I(sl.R),I(sl.N))
    C,T,R,M=sl.F; i0=int(clamp(t)*(len(C)-1)); a,b=max(0,i0-70),min(len(C),i0+71); h=sl.half; k=.72*h; rx,rz=h*math.sin(1.45),k*(1-math.cos(1.45)); lift=0
    for _ in range(4):
        P=V+np.array(N)*lift; d=((P[:,None]-C[None,a:b])**2).sum(2); j=a+d.argmin(1); q=P-C[j]; ok=j>=0; x=np.abs((q*R[j]).sum(1)); z=(q*M[j]).sum(1)
        need=np.where(x<rx-.14,k*(1-np.sqrt(np.clip(1-(x/h)**2,0,1))),np.where(x<h*1.12,rz+.15,-9)); e=np.where(ok,need+gap-z,-9).max()
        if e<=0 and _==0: lift+=max(e,-1.2)
        elif e>1e-3: lift+=e
        else: break
    return lift
class Rider:
    def __init__(s,cam,sl,name,h,cut,ax,cols,R=None,ay=None,flip=False,x=0,tilt=0,ph=0):
        s.cam=cam; s.sl=sl; s.h=h; s.R=R or h*.3; s.r=s.R*.42; s.x=x; s.tilt=tilt; s.ph=ph; s.ring=tube((0,0,0),(0,0,1),s.R,s.r,cols); s.b=ABear(cam,name,cut,ax,ay or cut-.03,flip); s.hid=None; v=np.empty(len(s.ring.data.vertices)*3,np.float32); s.ring.data.vertices.foreach_get('co',v); s.v=v.reshape(-1,3)[::2]
    def hide(s,h):
        if h!=s.hid: s.ring.hide_render=h; s.b.hide(h); s.hid=h
    def pose(s,t,tm,beat,off=Vector((0,0,0)),wave=0,spin=0,extra=0,lift=0,**k):
        s.hide(False); p,T,Rr,N=spos(s.sl,t,s.x+.10*math.sin(t*21+s.ph)*(1-extra)); up=(N*.94+Vector((0,0,1))*.10-s.cam.fwd*.05).normalized(); c=p+N*s.r; b=(T-up*T.dot(up)).normalized(); a=up.cross(b)
        M=Matrix((b,a,up)).transposed().to_4x4()@Matrix.Rotation(spin,4,'Z'); c=c+N*(trough_lift(s.sl,s.v@np.array(M.to_3x3()).T+np.array(c),t,N)+lift)+off; M.translation=c; s.ring.matrix_world=M; hop=abs(math.sin(math.pi*beat))
        s.b.pose(c+up*(s.r*.25+hop*.10*s.R)-s.cam.fwd*s.R*.05,s.h,tilt=s.tilt+5*math.sin(math.pi*beat+s.ph),sway=.05*math.sin(math.pi*beat+s.ph+.6),sq=.035*(1-hop)-.015,wave=wave,blink=s.b.blinks(tm),**k); return c
class Confetti:
    """cannon burst at t0, then endless fall"""
    def __init__(s,cam,n,cols,seed,box=((-80,1160),(-60,1980),(17.5,34)),size=.15,cannons=((60,2050),(1020,2050)),side=False):
        r=np.random.default_rng(seed); s.cam=cam; s.H=cam.H; s.tx=r.uniform(*box[0],n); s.ty=r.uniform(*box[1],n); s.d=r.uniform(*box[2],n)
        if side: s.tx=np.where(r.random(n)<.5,r.uniform(-40,150,n),r.uniform(930,1120,n))
        c=np.array(cannons,float)[r.integers(0,len(cannons),n)]; s.c=c; s.v=r.uniform(70,170,n); s.dl=r.uniform(0,.35,n); s.ax=r.normal(size=(n,3)); s.ax/=np.linalg.norm(s.ax,axis=1)[:,None]; s.w=r.uniform(3,9,n)*r.choice([-1,1],n); s.ph=r.uniform(0,6.3,n); w=size*r.uniform(.6,1.2,n); l=w*r.uniform(1.2,2.4,n); bend=r.uniform(-.9,.9,n)
        q=np.arange(6)/5-.5; s.loc=np.stack([np.stack([sg*w/2,a*l,bend*a*a*l*1.6],1) for a in q for sg in (-1,1)],1); s.n=n; s.obs=[]; s.idx=np.arange(n)%len(cols)
        for ci,c in enumerate(cols):
            I=np.flatnonzero(s.idx==ci); f=[(12*b+2*i,12*b+2*i+1,12*b+2*i+3,12*b+2*i+2) for b in range(len(I)) for i in range(5)]; s.obs.append((I,mesh('conf',np.zeros((12*len(I),3)),f,c)))
    def pose(s,t,t0):
        a=np.clip(t-t0-s.dl,0,None); H=s.H; g=1-np.exp(-a*3.6); x=s.c[:,0]+(s.tx-s.c[:,0])*g+22*np.sin(t*2+s.ph); y=s.c[:,1]+(s.ty-s.c[:,1])*g+s.v*np.clip(a-.5,0,None); y=np.where(a>1.2,(y+80)%(H+160)-80,y)
        cam=s.cam; P=np.array(cam.loc)+np.array(cam.fwd)*s.d[:,None]+np.array(cam.right)*((x-cam.W/2)*cam.k*s.d)[:,None]-np.array(cam.up)*((y-H/2)*cam.k*s.d)[:,None]
        th=s.ph+s.w*t; K=np.zeros((s.n,3,3)); K[:,0,1]=-s.ax[:,2];K[:,0,2]=s.ax[:,1];K[:,1,0]=s.ax[:,2];K[:,1,2]=-s.ax[:,0];K[:,2,0]=-s.ax[:,1];K[:,2,1]=s.ax[:,0]
        R=np.eye(3)+np.sin(th)[:,None,None]*K+(1-np.cos(th))[:,None,None]*(K@K); V=np.einsum('nij,nkj->nki',R,s.loc*(1 if t>t0 else 0))+P[:,None]
        for I,o in s.obs: o.data.vertices.foreach_set('co',V[I].astype(np.float32).ravel()); o.data.update(); o.hide_render=t<=t0
class Sparks:
    def __init__(s,n=300,seed=1):
        s.n=n; r=np.random.default_rng(seed); s.a=r.random(n); s.life=r.uniform(.35,.8,n); s.g=r.normal(size=(n,2)); s.sz=r.uniform(.5,1.3,n); ms=[mat('s1',(1,.42,.05),.4,0,0,2.2),mat('s2',(1,.70,.25),.4,0,0,3),mat('s3',(1,.16,.03),.4,0,0,2)]
        F=[(0,1,2),(0,2,3),(0,3,4),(0,4,1),(5,2,1),(5,3,2),(5,4,3),(5,1,4)]; s.o=mesh('sp',np.zeros((6*n,3)),[tuple(6*i+q for q in f) for i in range(n) for f in F],ms,[i%3 for i in range(n) for f in F],smooth=False)
    def pose(s,cam,O,ax,L,t,power=1):
        q=((t/s.life+s.a)%1); e=q**.8; ax=np.array(ax); O=np.array(O); r_=np.array(cam.right); u_=np.array(cam.up); sp=(.05+.34*e)*L*.42; p=O-ax*(L*(.03+1.55*e*power))[:,None]+r_*(s.g[:,0]*sp)[:,None]+u_*(s.g[:,1]*sp-.25*L*e*e)[:,None]; r=(L*.022*(1.15-e)*s.sz*(power>.02))[:,None]
        V=np.stack([p+ax*r*3,p+r_*r,p+u_*r,p-r_*r,p-u_*r,p-ax*r*3],1); s.o.data.vertices.foreach_set('co',V.astype(np.float32).ravel()); s.o.data.update()
class CamMove:
    def __init__(s,cam,bg): s.cam=cam; s.o=lib.S.camera; s.M0=Matrix.Translation(cam.loc)@cam.R.to_4x4(); s.bg=bg
    def set(s,dx=0,dy=0,dz=0,roll=0,yaw=0,pitch=0):
        M=s.M0@Matrix.Translation((dx,dy,dz))@Matrix.Rotation(yaw,4,'Y')@Matrix.Rotation(pitch,4,'X')@Matrix.Rotation(roll,4,'Z'); s.o.rotation_mode='QUATERNION'; s.o.matrix_world=M; s.bg.matrix_world=M@s.M0.inverted()
def chase_slide(sl,step=.75,r=.075):
    ems=[]; ms=[]
    for q in range(3):
        m=mat(f'sb{q}',(1,.66,.24),.3,0,0,2.6); ems.append(m.node_tree.nodes['Principled BSDF'].inputs['Emission Strength']); me=bpy.data.meshes.new('l'); bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=2,radius=r); bm.to_mesh(me); bm.free(); me.materials.append(m); ms.append(me)
    d=0; j=0; obs=[]
    while d<sl.L[-1]:
        i=min(int(np.searchsorted(sl.L,d)),sl.n-1)
        for sd in (0,-1): x,z=sl.prof[sd]; o=bpy.data.objects.new('l',ms[j%3]); o.location=Vector(sl.C[i]+sl.R[i]*x*1.1+sl.N[i]*(z-.17)); lib.S.collection.objects.link(o); obs.append((i,o))
        d+=step; j+=1
    return ems,obs
def setup_fast(spp):
    S=lib.S; S.cycles.samples=spp; S.render.use_persistent_data=True; S.cycles.use_adaptive_sampling=False; S.cycles.seed=7; S.cycles.max_bounces=4; S.cycles.diffuse_bounces=1; S.cycles.glossy_bounces=2; S.render.image_settings.compression=15
def frames(argv,total):
    if ':' in argv: a,b,c=(argv.split(':')+['1'])[:3]; return range(int(a or 0),int(b or total),int(c))
    return [int(x) for x in argv.split(',')]
