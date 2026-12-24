import bpy, math, random, os, numpy as np
from mathutils import Vector, Matrix
import uharfbuzz as hb
from PIL import Image, ImageDraw, ImageFont
from skimage.morphology import medial_axis
D = os.path.dirname(os.path.abspath(__file__)); FONT = D + '/work/velvety.otf'
RED=(.62,.012,.018); GOLD=(1,.60,.13); BLUE=(.02,.075,.52); YEL=(1,.55,.03); CREAM=(1,.90,.72); PINK=(1,.13,.38); TEAL=(.0,.42,.45)
S = None
def reset(W, H, scale, spp):
    global S
    bpy.ops.wm.read_factory_settings(use_empty=True); S = bpy.context.scene
    S.render.engine='CYCLES'; c=S.cycles; c.device='CPU'; c.samples=spp; c.use_denoising=True; c.denoiser='OPENIMAGEDENOISE'
    c.max_bounces=6; c.transparent_max_bounces=24; c.diffuse_bounces=2; c.glossy_bounces=3; c.caustics_reflective=False; c.caustics_refractive=False
    c.sample_clamp_indirect=4; c.use_adaptive_sampling=True; c.adaptive_threshold=.02
    r=S.render; r.resolution_x=W; r.resolution_y=H; r.resolution_percentage=int(scale*100); r.film_transparent=False
    S.view_settings.view_transform='Standard'; S.view_settings.look='None'; r.image_settings.file_format='PNG'; r.use_persistent_data=False
    S.world=bpy.data.worlds.new('w'); S.world.use_nodes=True
def world(top, bot, k=1):
    n=S.world.node_tree.nodes; l=S.world.node_tree.links; bg=n.get('Background') or n.new('ShaderNodeBackground')
    out=n.get('World Output') or n.new('ShaderNodeOutputWorld'); l.new(bg.outputs[0],out.inputs[0])
    tc=n.new('ShaderNodeTexCoord'); sp=n.new('ShaderNodeSeparateXYZ'); cr=n.new('ShaderNodeValToRGB'); mp=n.new('ShaderNodeMapRange'); mp.inputs[1].default_value=-1
    l.new(tc.outputs['Generated'],sp.inputs[0]); l.new(sp.outputs[2],mp.inputs[0]); l.new(mp.outputs[0],cr.inputs[0]); l.new(cr.outputs[0],bg.inputs[0])
    cr.color_ramp.elements[0].color=(*bot,1); cr.color_ramp.elements[0].position=.4; cr.color_ramp.elements[1].color=(*top,1); cr.color_ramp.elements[1].position=.75; bg.inputs[1].default_value=k
class Cam:
    def __init__(s, loc, target, fovx, W, H, fstop=None, focus=None):
        c=bpy.data.cameras.new('c'); o=bpy.data.objects.new('c',c); S.collection.objects.link(o); S.camera=o
        c.sensor_fit='HORIZONTAL'; c.angle_x=math.radians(fovx); c.clip_end=500
        s.loc=Vector(loc); q=(Vector(target)-s.loc).to_track_quat('-Z','Y'); o.location=s.loc; o.rotation_mode='QUATERNION'; o.rotation_quaternion=q
        s.R=q.to_matrix(); s.right=s.R@Vector((1,0,0)); s.up=s.R@Vector((0,1,0)); s.fwd=s.R@Vector((0,0,-1)); s.W=W; s.H=H; s.k=2*math.tan(math.radians(fovx)/2)/W
        if fstop: c.dof.use_dof=True; c.dof.aperture_fstop=fstop; c.dof.focus_distance=focus
    def at(s,px,py,d): return s.loc+s.fwd*d+s.right*((px-s.W/2)*s.k*d)-s.up*((py-s.H/2)*s.k*d)
    def px(s,p):
        v=Vector(p)-s.loc; d=v.dot(s.fwd); return (s.W/2+v.dot(s.right)/(s.k*d), s.H/2-v.dot(s.up)/(s.k*d), d)
    def size(s,n,d): return n*s.k*d
_m={}
def mat(name, col, rough=.25, metal=0, coat=1, emit=0, bump=None):
    if name in _m and _m[name][1] is S: return _m[name][0]
    m=bpy.data.materials.new(name); m.use_nodes=True; b=m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value=(*col,1); b.inputs['Roughness'].default_value=rough; b.inputs['Metallic'].default_value=metal
    b.inputs['Coat Weight'].default_value=coat; b.inputs['Coat Roughness'].default_value=.05
    if emit: b.inputs['Emission Color'].default_value=(*col,1); b.inputs['Emission Strength'].default_value=emit
    if bump:
        n=m.node_tree.nodes; t=n.new('ShaderNodeTexNoise'); t.inputs['Scale'].default_value=bump[0]; t.inputs['Detail'].default_value=3
        bp=n.new('ShaderNodeBump'); bp.inputs['Strength'].default_value=bump[1]; bp.inputs['Distance'].default_value=.1; m.node_tree.links.new(t.outputs[0],bp.inputs['Height']); m.node_tree.links.new(bp.outputs[0],b.inputs['Normal'])
    _m[name]=(m,S); return m
def mesh(name, v, f, ms, idx=None, smooth=True, uv=None):
    me=bpy.data.meshes.new(name); me.from_pydata([tuple(map(float,p)) for p in v],[],[tuple(map(int,q)) for q in f])
    for m in (ms if isinstance(ms,(list,tuple)) else [ms]): me.materials.append(m)
    if idx is not None: me.polygons.foreach_set('material_index',list(map(int,idx)))
    if smooth: me.polygons.foreach_set('use_smooth',[True]*len(me.polygons))
    if uv is not None:
        u=me.uv_layers.new(); 
        for l in me.loops: u.data[l.index].uv=uv[l.vertex_index]
    o=bpy.data.objects.new(name,me); S.collection.objects.link(o); return o
def area(loc, target, size, power, col=(1,1,1)):
    l=bpy.data.lights.new('a','AREA'); l.energy=power; l.size=size; l.color=col; o=bpy.data.objects.new('a',l); o.location=loc
    o.rotation_mode='QUATERNION'; o.rotation_quaternion=(Vector(target)-Vector(loc)).to_track_quat('-Z','Y'); S.collection.objects.link(o); o.visible_camera=False; return o
def img_mat(path, strength=1, alpha=True, tint=(1,1,1)):
    m=bpy.data.materials.new('img'); m.use_nodes=True; t=m.node_tree; n=t.nodes; n.clear(); im=n.new('ShaderNodeTexImage'); im.image=bpy.data.images.load(path,check_existing=True); im.interpolation='Cubic'; im.extension='CLIP'
    e=n.new('ShaderNodeEmission'); e.inputs[1].default_value=strength; o=n.new('ShaderNodeOutputMaterial')
    mx=n.new('ShaderNodeVectorMath'); mx.operation='MULTIPLY'; mx.inputs[1].default_value=tint; t.links.new(im.outputs[0],mx.inputs[0]); t.links.new(mx.outputs[0],e.inputs[0])
    if alpha:
        tr=n.new('ShaderNodeBsdfTransparent'); a=n.new('ShaderNodeMixShader'); t.links.new(im.outputs[1],a.inputs[0]); t.links.new(tr.outputs[0],a.inputs[1]); t.links.new(e.outputs[0],a.inputs[2]); t.links.new(a.outputs[0],o.inputs[0])
    else: t.links.new(e.outputs[0],o.inputs[0])
    return m
def backdrop(cam, path, d=120):
    p=[cam.at(-40,cam.H+40,d),cam.at(cam.W+40,cam.H+40,d),cam.at(cam.W+40,-40,d),cam.at(-40,-40,d)]
    o=mesh('bg',p,[(0,1,2,3)],img_mat(path,1,False),smooth=False,uv=[(0,0),(1,0),(1,1),(0,1)]); o.visible_shadow=False; o.visible_diffuse=False; return o
def bear(cam, name, anchor, h, cut=1.0, ax=.5, ay=1.0, flip=False, tilt=0, shade=1.0):
    """anchor: world point that sits at texture position (ax, ay from top); cut: visible part from the top"""
    path=f'{D}/tex/{name}.png'; w0,h0=Image.open(path).size; w=h*w0/h0; a=math.radians(tilt); r=cam.right*math.cos(a)+cam.up*math.sin(a); u=cam.up*math.cos(a)-cam.right*math.sin(a); A=Vector(anchor)
    X=lambda x:(1-x if flip else x); f=lambda x,y:A+r*((x-(1-ax if flip else ax))*w)-u*((y-ay)*h)
    v=[f(0,cut),f(1,cut),f(1,0),f(0,0)]; uv=[(X(0),1-cut),(X(1),1-cut),(X(1),1),(X(0),1)]
    return mesh('bear_'+name,v,[(0,1,2,3)],img_mat(path,1,True,(shade,)*3),smooth=False,uv=uv)
# ---------- lettering ----------
_f=ImageFont.truetype(FONT,400)
def bulbs(ch, gap):
    im=Image.new('L',(700,800)); ImageDraw.Draw(im).text((120,60),ch,font=_f,fill=255); a=np.asarray(im)>128; sk,dist=medial_axis(a,return_distance=True)
    ys,xs=np.nonzero(sk&(dist>17)); base=60+_f.getmetrics()[0]; P=np.stack([(xs-120)/400,(base-ys)/400],1); rng=np.random.default_rng(3); out=[]
    if not len(P): return out
    cur=P[np.argmin(P[:,0]-P[:,1])]; left=np.ones(len(P),bool)
    while left.any():       # walk along the skeleton so that bulbs are evenly spaced
        out.append(cur); d=np.hypot(*(P-cur).T); left&=d>=gap*.98
        if not left.any(): break
        i=np.flatnonzero(left); cur=P[i[np.argmin(d[i])]]
    return out
def layout(txt):
    blob=hb.Blob.from_file_path(FONT); ft=hb.Font(hb.Face(blob)); b=hb.Buffer(); b.add_str(txt); b.guess_segment_properties(); hb.shape(ft,b,{'kern':True,'liga':False}); x=0; r=[]
    for i,p in zip(b.glyph_infos,b.glyph_positions): r.append((txt[i.cluster],x+p.x_offset/1000)); x+=p.x_advance/1000
    return r,x
from fontTools.ttLib import TTFont
from fontTools.pens.recordingPen import DecomposingRecordingPen
from shapely.geometry import Polygon
from shapely.ops import unary_union
_tt=TTFont(FONT); _gs=_tt.getGlyphSet(); _cm=_tt.getBestCmap(); _gp={}; _gc={}
def outline(ch):
    if ch in _gp: return _gp[ch]
    pen=DecomposingRecordingPen(_gs); _gs[_cm[ord(ch)]].draw(pen); cs=[];cur=[]
    for op,a in pen.value:
        if op=='moveTo': cur=[a[0]]
        elif op=='lineTo': cur.append(a[0])
        elif op=='curveTo':
            p0=np.array(cur[-1],float); p1,p2,p3=[np.array(q,float) for q in a]
            for t in np.linspace(0,1,15)[1:]: cur.append(tuple((1-t)**3*p0+3*(1-t)**2*t*p1+3*(1-t)*t*t*p2+t**3*p3))
        elif op in('closePath','endPath') and len(cur)>2: cs.append(np.array(cur)/1000)
    g=None
    for c in sorted(cs,key=lambda c:-abs(Polygon(c).area)):
        p=Polygon(c).buffer(0); g=p if g is None else (g.difference(p) if g.contains(p.representative_point()) else g.union(p))
    _gp[ch]=g; return g
def glyph(ch, off, ext, bev, m):
    key=(ch,off,ext,bev,m.name,id(S))
    if key not in _gc:
        g=outline(ch).buffer(off-bev,quad_segs=10).simplify(.0008); c=bpy.data.curves.new('t','CURVE'); c.dimensions='2D'; c.fill_mode='BOTH'; c.extrude=ext; c.bevel_depth=bev; c.bevel_resolution=4; c.materials.append(m)
        for p in (g.geoms if hasattr(g,'geoms') else [g]):
            for ring in [p.exterior,*p.interiors]:
                q=list(ring.coords)[:-1]; sp=c.splines.new('POLY'); sp.points.add(len(q)-1); sp.use_cyclic_u=True
                for k,(x,y) in enumerate(q): sp.points[k].co=(x,y,0,1)
        _gc[key]=c
    o=bpy.data.objects.new('t',_gc[key]); S.collection.objects.link(o); return o
def sign(cam, txt, cx, cy, em, depth, arc=0, rot=0, slant=0, wob=0, gap=.135, bulb=.030, face=None, rim=None, bulbmat=None, yaw=0, thick=.16, track=0, umlaut=(), fat=1):
    """marquee letters; cx/cy = pixel centre of the line (x-height middle), em = pixel size of 1 em"""
    face=face or mat('face',(1,.47,.018),.42,0,.12,.36); shell=mat('shell',(.60,.006,.016),.28,0,.35); rim=rim or mat('rim',GOLD,.18,1); bulbmat=bulbmat or mat('bulbL',(1,.86,.60),.3,0,0,3.2)
    k=cam.size(em,depth); O=cam.at(cx,cy,depth); g,wd=layout(txt); n=len(g); wd+=track*(n-1); bv=[]; bf=[]
    base=Matrix.Translation(O)@(cam.R@Matrix.Rotation(math.radians(rot),3,'Z')@Matrix.Rotation(math.radians(yaw),3,'Y')).to_4x4()@Matrix.Scale(k,4)
    for i,(ch,x) in enumerate(g):
        if ch==' ': continue
        x+=track*i; u=(x+.25-wd/2)/(wd/2); a=math.radians(-arc*u+(wob*(-1)**i)); y=-.25-(math.sin(math.radians(abs(arc)))*(u*u)*wd*.25)*(1 if arc>0 else -1)
        M=base@Matrix.Translation((x-wd/2+.25,y+.25+(.018*wob*(-1)**i if wob else 0),i*.004))@Matrix.Rotation(a,4,'Z')@Matrix.Translation((-.25,-.25,0))
        G=[(ch if ch!='ä' else 'a',0,0)]+([('.',.10,.585),('.',.335,.60)] if ch=='ä' else [])
        for c2,dx,dy in G:
          for off,ext,bev,m,z in ((.040*fat,thick,.020,shell,-thick*.55),(.022*fat,.02,.014,rim,thick*.50),(-.008,.03,.016,face,thick*.62)):
            o=glyph(c2,off,ext,bev,m); o.matrix_world=M@Matrix.Translation((dx,dy,z))
        zz=thick*.62+.03+.018
        for p in bulbs('a' if ch=='ä' else ch,gap): bv.append(M@Vector((p[0],p[1],zz)))
        if ch in umlaut: pass
    me=bpy.data.meshes.new('b'); 
    import bmesh; bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=2,radius=bulb*k); bm.to_mesh(me); bm.free(); me.polygons.foreach_set('use_smooth',[True]*len(me.polygons)); me.materials.append(bulbmat)
    for p in bv: o=bpy.data.objects.new('b',me); o.location=p; S.collection.objects.link(o)
    return bv
# ---------- slide ----------
def spline(P, n=260):
    P=np.array(P,float); Q=np.vstack([2*P[0]-P[1],P,2*P[-1]-P[-2]]); out=[]; seg=len(P)-1
    for t in np.linspace(0,seg-1e-6,n):
        i=int(t); u=t-i; a,b,c,d=Q[i:i+4]; out.append(.5*((2*b)+(c-a)*u+(2*a-5*b+4*c-d)*u*u+(3*b-a-3*c+d)*u**3))
    return np.array(out)
class Slide:
    def __init__(s, P, half=1.75, bank=.5, n=260, inner=None, outer=None, rim=None, stripes=None):
        s.C=spline(P,n); T=np.gradient(s.C,axis=0); T/=np.linalg.norm(T,axis=1)[:,None]; s.T=T; up=np.array([0,0,1.]); R=np.cross(T,up); R/=np.linalg.norm(R,axis=1)[:,None]
        cur=np.gradient(T,axis=0); cur=np.convolve((cur*R).sum(1),np.ones(25)/25,'same'); ang=np.clip(cur*n*.10*bank,-.6,.6)
        N=np.cross(R,T); s.R=R*np.cos(ang)[:,None]+N*np.sin(ang)[:,None]; s.N=np.cross(s.R,T); s.half=half
        L=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(s.C,axis=0),axis=1))]); s.L=L
        prof=[(half*math.sin(a),half*.72*(1-math.cos(a))) for a in np.linspace(-1.45,1.45,29)]; m=len(prof)
        v=[];f=[];idx=[]; o=[(x*1.045,z-.10) for x,z in prof]
        for i in range(n):
            for x,z in prof: v.append(s.C[i]+s.R[i]*x+s.N[i]*z)
            for x,z in o: v.append(s.C[i]+s.R[i]*x+s.N[i]*z)
        for i in range(n-1):
            st=int(L[i]/1.5)%2
            for j in range(m-1):
                a=i*2*m+j; b=a+2*m; f.append((a,b,b+1,a+1)); idx.append((0 if 3<j<m-5 else 2) if st else (1 if 3<j<m-5 else 2))
                a+=m;b+=m; f.append((a,a+1,b+1,b)); idx.append(2)
        mesh('slide',v,f,[inner or mat('in',(.85,.03,.03),.14),stripes or mat('in2',(1,.80,.55),.14),outer or mat('out',RED,.2)],idx)
        for sd in (0,-1):
            x,z=prof[sd]; c=bpy.data.curves.new('rail','CURVE'); c.dimensions='3D'; c.bevel_depth=.13; c.bevel_resolution=4; sp=c.splines.new('POLY'); sp.points.add(n-1)
            for i in range(n): sp.points[i].co=(*(s.C[i]+s.R[i]*x*1.02+s.N[i]*z),1)
            c.materials.append(rim or mat('rim',GOLD,.18,1)); ob=bpy.data.objects.new('rail',c); S.collection.objects.link(ob)
        s.prof=prof; s.n=n
    def pos(s,t,x=0,up=0):
        i=int(np.clip(t,0,1)*(s.n-1)); return Vector(s.C[i]+s.R[i]*x+s.N[i]*up),Vector(s.T[i]),Vector(s.R[i]),Vector(s.N[i])
    def lights(s, step=.75, m=None, r=.075):
        m=m or mat('bulb',(1,.66,.24),.3,0,0,2.6); import bmesh; me=bpy.data.meshes.new('l'); bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=2,radius=r); bm.to_mesh(me); bm.free(); me.materials.append(m); d=0
        while d<s.L[-1]:
            i=int(np.searchsorted(s.L,d)); i=min(i,s.n-1)
            for sd in (0,-1):
                x,z=s.prof[sd]; o=bpy.data.objects.new('l',me); o.location=Vector(s.C[i]+s.R[i]*x*1.1+s.N[i]*(z-.17)); S.collection.objects.link(o)
            d+=step
def tube(center, normal, R, r, cols, twist=0, n=72, m=24):
    N=Vector(normal).normalized(); A=N.orthogonal().normalized(); B=N.cross(A); v=[];f=[];idx=[]; k=len(cols)
    for i in range(n):
        a=2*math.pi*i/n+twist; d=A*math.cos(a)+B*math.sin(a)
        for j in range(m): b=2*math.pi*j/m; v.append(Vector(center)+d*(R+r*math.cos(b))+N*(r*math.sin(b)))
    seg=k*max(1,round(8/k))
    for i in range(n):
        for j in range(m): f.append((i*m+j,((i+1)%n)*m+j,((i+1)%n)*m+(j+1)%m,i*m+(j+1)%m)); idx.append(int(i/n*seg)%k)
    return mesh('tube',v,f,cols,idx)
def trough_lift(sl,V,t,N,gap=.09):
    # smallest move along N that frees every ring point from the half-pipe (walls, floor and rails)
    if not hasattr(sl,'F'):
        g=np.linspace(0,sl.n-1,(sl.n-1)*4+1); I=lambda A:np.stack([np.interp(g,np.arange(sl.n),A[:,c]) for c in range(3)],1); sl.F=(I(sl.C),I(sl.T),I(sl.R),I(sl.N))
    C,T,R,M=sl.F; i0=int(min(1,max(0,t))*(len(C)-1)); a,b=max(0,i0-70),min(len(C),i0+71); h=sl.half; k=.72*h; rx,rz=h*math.sin(1.45),k*(1-math.cos(1.45)); lift=0
    for _ in range(4):
        P=V+np.array(N)*lift; d=((P[:,None]-C[None,a:b])**2).sum(2); j=a+d.argmin(1); q=P-C[j]; ok=j>=0; x=np.abs((q*R[j]).sum(1)); z=(q*M[j]).sum(1)
        need=np.where(x<rx-.14,k*(1-np.sqrt(np.clip(1-(x/h)**2,0,1))),np.where(x<h*1.12,rz+.15,-9)); e=np.where(ok,need+gap-z,-9).max()
        if e<=0 and _==0: lift+=max(e,-1.2)
        elif e>1e-3: lift+=e
        else: break
    return lift
RINGS=[]
def rider(cam, sl, t, name, h, cut, ax=.5, x=0, flip=False, tilt=0, cols=None, R=None, twist=0, lift=0, shade=1, ay=None):
    p,T,Rr,N=sl.pos(t,x); up=(N*.94+Vector((0,0,1))*.10-cam.fwd*.05).normalized(); R=R or h*.30; r=R*.42; c=p+N*r
    o=tube(c,up,R,r,cols,twist); V=np.array([v.co for v in o.data.vertices]); d=N*(trough_lift(sl,V,t,N)+lift); o.location=d; c=c+d; o.name='ring_'+name; RINGS.append(o)
    bear(cam,name,c+up*r*.25-cam.fwd*R*.05,h,cut,ax,ay or cut-.03,flip,tilt,shade); return c
def clipcheck():
    from mathutils.bvhtree import BVHTree
    bpy.context.view_layer.update(); dep=bpy.context.evaluated_depsgraph_get()
    def tr(o):
        e=o.evaluated_get(dep); m=e.to_mesh(); t=BVHTree.FromPolygons([o.matrix_world@v.co for v in m.vertices],[tuple(p.vertices) for p in m.polygons]); e.to_mesh_clear(); return t
    sol=[(o.name,tr(o)) for o in S.objects if o.type in('MESH','CURVE') and (o.name.startswith(('slide','rail')) or any(m and m.name.startswith('foil') for m in o.data.materials))]; rg=[(o.name,tr(o)) for o in RINGS]
    print('CLIP',[n for n,_ in sol],{n:[m for m,q in sol+rg[i+1:] if t.overlap(q)] for i,(n,t) in enumerate(rg)})
def confetti(cam, n, box, size, cols, seed=1, avoid=None):
    rng=random.Random(seed)
    for ci,c in enumerate(cols):
        v=[];f=[]
        for _ in range(n//len(cols)):
            px=rng.uniform(*box[0]); py=rng.uniform(*box[1]); d=rng.uniform(*box[2])
            if avoid and avoid(px,py,d): continue
            o=cam.at(px,py,d); q=Matrix.Rotation(rng.uniform(0,6.3),3,Vector((rng.gauss(0,1),rng.gauss(0,1),rng.gauss(0,1))).normalized()); w=size*rng.uniform(.6,1.2); l=w*rng.uniform(1.2,2.6); bend=rng.uniform(-.9,.9); b=len(v)
            for i in range(6):
                a=(i/5-.5); 
                for sgn in (-1,1): v.append(o+q@Vector((sgn*w/2,a*l,bend*a*a*l*1.6)))
            for i in range(5): f.append((b+2*i,b+2*i+1,b+2*i+3,b+2*i+2))
        if v: mesh('conf',v,f,c)
def streamer(cam, px, py, d, turns, rad, length, m, ang=0, seed=0, w=.16):
    v=[];f=[];O=cam.at(px,py,d); a0=math.radians(ang); ax=cam.right*math.cos(a0)+cam.up*math.sin(a0); e1=(cam.up*math.cos(a0)-cam.right*math.sin(a0)); e2=cam.fwd; n=turns*28
    for i in range(n+1):
        t=i/n; an=t*turns*2*math.pi+seed; r=rad*(.45+.55*t); c=O+ax*(length*t)+e1*(math.sin(t*3+seed)*length*.08)+e1*math.cos(an)*r+e2*math.sin(an)*r
        v+= [c-ax*w/2,c+ax*w/2]
        if i<n: f.append((2*i,2*i+1,2*i+3,2*i+2))
    return mesh('str',v,f,m)
def balloon(cam, px, py, d, rpx, m, string=True):
    r=cam.size(rpx,d); O=cam.at(px,py,d); v=[];f=[];n=32;k=20
    for i in range(k+1):
        th=math.pi*i/k; rr=math.sin(th)*r*(1-.10*math.cos(th)*-1*(1 if th>1.57 else 0)); z=math.cos(th)*r*(1.12 if th<1.57 else 1.32)
        for j in range(n): a=2*math.pi*j/n; v.append(O+Vector((rr*math.cos(a),rr*math.sin(a),z)))
    for i in range(k):
        for j in range(n): f.append((i*n+j,(i+1)*n+j,(i+1)*n+(j+1)%n,i*n+(j+1)%n))
    mesh('bal',v,f,m)
def render(path): S.render.filepath=path; bpy.ops.render.render(write_still=True)
def lathe(O, ax, prof, m, n=40):
    A=Vector(ax).normalized(); e1=A.orthogonal().normalized(); e2=A.cross(e1); v=[];f=[]
    for z,r in prof:
        for j in range(n): a=2*math.pi*j/n; v.append(Vector(O)+A*z+e1*(r*math.cos(a))+e2*(r*math.sin(a)))
    for i in range(len(prof)-1):
        for j in range(n): f.append((i*n+j,i*n+(j+1)%n,(i+1)*n+(j+1)%n,(i+1)*n+j))
    return mesh('lathe',v,f,m)
def rocket(cam, px, py, d, Lp, ang, cols, seed=0):
    L=cam.size(Lp,d); a=math.radians(ang); ax=cam.right*math.cos(a)+cam.up*math.sin(a)-cam.fwd*.18; ax.normalize(); O=cam.at(px,py,d)-ax*L/2; r=L*.13; k=6
    for i in range(k): z0=L*.70*i/k; z1=L*.70*(i+1)/k; lathe(O,ax,[(z0,0),(z0,r),(z1,r),(z1,0)] if i in(0,k-1) else [(z0,r),(z1,r)],cols[i%2])
    lathe(O,ax,[(L*.69,r*1.32),(L*.70,r*1.36),(L*.73,r*1.25),(L*1.0,.02),(L*1.0,0)],cols[2]); lathe(O,ax,[(L*.685,r*1.05),(L*.69,r*1.36),(L*.70,r*1.36)],mat('rim',GOLD,.18,1)); lathe(O,ax,[(-.02*L,r*1.06),(.03*L,r*1.06)],mat('rim',GOLD,.18,1))
    s=ax.cross(cam.fwd).normalized(); lathe(O-ax*L*.95-s*r*1.1,ax,[(0,.02*L),(L*1.5,.02*L)],mat('stick',(.75,.42,.16),.5,0,.3))
    return O,ax,L
def sparks(cam, O, ax, L, n=260, seed=1):
    rng=random.Random(seed); ms=[mat('s1',(1,.42,.05),.4,0,0,2.2),mat('s2',(1,.70,.25),.4,0,0,3),mat('s3',(1,.16,.03),.4,0,0,2)]
    for ci,m in enumerate(ms):
        v=[];f=[]
        for _ in range(n//3):
            t=rng.random()**.8; sp=.05+.34*t; p=O-ax*(L*(.03+1.55*t))+cam.right*rng.gauss(0,1)*L*sp*.42+cam.up*rng.gauss(0,1)*L*sp*.42; r=L*.022*(1.15-t)*rng.uniform(.5,1.3); b=len(v)
            v+=[p+ax*r*3,p+cam.right*r,p+cam.up*r,p-cam.right*r,p-cam.up*r,p-ax*r*3]; f+=[(b,b+1,b+2),(b,b+2,b+3),(b,b+3,b+4),(b,b+4,b+1),(b+5,b+2,b+1),(b+5,b+3,b+2),(b+5,b+4,b+3),(b+5,b+1,b+4)]
        mesh('sp',v,f,m,smooth=False)

def arrow(cam, px, py, d, wp, hp, rot, m, r, z=.0):
    k=cam.size(1,d); a=math.radians(rot); X=cam.right*math.cos(a)+cam.up*math.sin(a); Y=cam.up*math.cos(a)-cam.right*math.sin(a); O=cam.at(px,py,d)+cam.fwd*(.35+z); w,h=wp*k/2,hp*k/2; pts=[(-w,-h),(w*.72,-h),(w*.72,-h*1.55),(w*1.28,0),(w*.72,h*1.55),(w*.72,h),(-w,h),(-w*.86,0)]
    c=bpy.data.curves.new('ar','CURVE'); c.dimensions='2D'; c.fill_mode='BOTH'; c.extrude=.12; c.bevel_depth=.06; c.bevel_resolution=3; sp=c.splines.new('POLY'); sp.points.add(len(pts)-1); sp.use_cyclic_u=True
    for i,p in enumerate(pts): sp.points[i].co=(*p,0,1)
    c.materials.append(m); o=bpy.data.objects.new('ar',c); S.collection.objects.link(o); Mx=Matrix((X,Y,-cam.fwd)).transposed().to_4x4(); Mx.translation=O; o.matrix_world=Mx
    f=[O+X*x*1.02+Y*y*1.04-cam.fwd*.2 for x,y in pts]
    c=bpy.data.curves.new('rl','CURVE'); c.dimensions='3D'; c.bevel_depth=r; sp=c.splines.new('POLY'); sp.points.add(len(pts)-1); sp.use_cyclic_u=True
    for i,p in enumerate(f): sp.points[i].co=(*p,1)
    c.materials.append(mat('rim',GOLD,.18,1)); o=bpy.data.objects.new('rl',c); S.collection.objects.link(o)
def digits(cam, spec, d, m, lean=0):
    """foil balloon numerals: spec = [(digit, cx, cy, w, h, r)] in pixels"""
    k=cam.size(1,d); C={'2':[[(-.86,.42),(-.66,.84),(-.05,1.0),(.62,.80),(.72,.36),(.38,-.12),(-.22,-.56),(-.92,-1)],[(-.92,-1),(0,-.965),(.94,-1)]],'7':[[(-1,.95),(-.3,1),(.4,1),(.98,1)],[(.98,1),(.52,.34),(.02,-.34),(-.36,-1)]]}; out={}
    for ch,cx,cy,w,h,r in spec:
        O=cam.at(cx,cy,d); W2=(w/2-r)*k; H2=(h/2-r)*k; R=r*k
        paths=C.get(ch) or [[(math.copysign(abs(math.cos(a))**.86,math.cos(a)),math.copysign(abs(math.sin(a))**.92,math.sin(a))) for a in np.linspace(0,2*math.pi,73)]]
        for pi,p in enumerate(paths):
            closed=ch=='0'; P=np.array(p,float)
            if not closed: P=spline(np.c_[P,np.zeros(len(P))],90)[:,:2]
            P=P*[W2,H2]; n=len(P)-(1 if closed else 0); P=P[:n]; T=(np.roll(P,-1,0)-np.roll(P,1,0)) if closed else np.gradient(P,axis=0); T/=np.linalg.norm(T,axis=1)[:,None]; M=56; v=[];f=[]
            rng=np.random.default_rng(ord(ch)+pi); ph=rng.uniform(0,6.3,6); s=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(P,axis=0),axis=1))])/R
            rings=[]
            if not closed:
                for q in np.linspace(1.45,.05,9): rings.append((P[0]-T[0]*R*math.sin(q),T[0],math.cos(q),s[0]))
            rings+=[(P[i],T[i],1,s[i]) for i in range(n)]
            if not closed:
                for q in np.linspace(.05,1.45,9): rings.append((P[-1]+T[-1]*R*math.sin(q),T[-1],math.cos(q),s[-1]))
            for c0,t,sc,ss in rings:
                nx=np.array([-t[1],t[0]])
                for j in range(M):
                    a=2*math.pi*j/M; side=abs(math.cos(a)); crease=side**7*(.024*math.sin(ss*7+ph[0])+.018*math.sin(ss*12.7+ph[1]+(1 if math.cos(a)>0 else 2)))
                    rr=R*sc*(1+crease+.012*math.sin(ss*2.3+a*2+ph[2])); depth=.92
                    q=c0+nx*rr*math.cos(a)*(1+.05*side**20); v.append(O+cam.right*q[0]+cam.up*q[1]-cam.fwd*rr*math.sin(a)*depth)
            K=len(rings)
            for i in range(K if closed else K-1):
                for j in range(M): f.append((i*M+j,i*M+(j+1)%M,((i+1)%K)*M+(j+1)%M,((i+1)%K)*M+j))
            mesh('dig',v,f,m)
def cloud(cam, px, py, d, wpx, seed=0, m=None):
    import bmesh; rng=random.Random(seed); k=cam.size(1,d); m=m or mat('cloud',(1,.93,.90),.9,0,0,.10); O=cam.at(px,py,d); n=9
    for i in range(n):
        u=i/(n-1)*2-1; r=wpx*k*(.10+.13*(1-u*u))*rng.uniform(.85,1.2); bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=4,radius=r); me=bpy.data.meshes.new('cl'); bm.to_mesh(me); bm.free(); me.polygons.foreach_set('use_smooth',[True]*len(me.polygons)); me.materials.append(m)
        o=bpy.data.objects.new('cl',me); o.location=O+cam.right*u*wpx*k*.40+cam.up*(r*.55)+cam.fwd*rng.uniform(-.3,.3); S.collection.objects.link(o)
def balls(xr, yr, z, r, cols, seed=1, hfun=None, avoid=None):
    import bmesh; rng=random.Random(seed); mm=[]
    for c in cols:
        bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=4,radius=r); me=bpy.data.meshes.new('ball'); bm.to_mesh(me); bm.free(); me.polygons.foreach_set('use_smooth',[True]*len(me.polygons)); me.materials.append(c); mm.append(me)
    y=yr[0]; row=0
    while y<yr[1]:
        x=xr[0]+(r if row%2 else 0)
        while x<xr[1]:
            for lay in (0,1):
                p=Vector((x+rng.uniform(-.3,.3)*r+lay*r,y+rng.uniform(-.3,.3)*r+lay*r*.6,z+(hfun(x,y) if hfun else 0)+rng.uniform(-.35,.35)*r-lay*r*1.5)); o=bpy.data.objects.new('ball',rng.choice(mm)); o.location=p; S.collection.objects.link(o)
            x+=2.02*r
        y+=1.78*r; row+=1

def board(cam, px, py, d, wp, hp, rot, m, r=.045):
    k=cam.size(1,d); a=math.radians(rot); X=cam.right*math.cos(a)+cam.up*math.sin(a); Y=cam.up*math.cos(a)-cam.right*math.sin(a); O=cam.at(px,py,d)+cam.fwd*.35; w,h=wp*k/2,hp*k/2
    pts=list(Polygon([(-w+h,-.01),(w-h,-.01),(w-h,.01),(-w+h,.01)]).buffer(h,quad_segs=14).exterior.coords)[:-1]
    for nm,mt,z,dim in (('bo',m,0,2),('br',mat('rim',GOLD,.18,1),.2,3)):
        c=bpy.data.curves.new(nm,'CURVE'); c.dimensions='2D' if dim==2 else '3D'; c.bevel_depth=.06 if dim==2 else r; c.bevel_resolution=3
        if dim==2: c.fill_mode='BOTH'; c.extrude=.12
        sp=c.splines.new('POLY'); sp.points.add(len(pts)-1); sp.use_cyclic_u=True
        for i,p in enumerate(pts): sp.points[i].co=(p[0],p[1],0,1)
        c.materials.append(mt); o=bpy.data.objects.new(nm,c); S.collection.objects.link(o); M=Matrix((X,Y,-cam.fwd)).transposed().to_4x4(); M.translation=O-cam.fwd*z; o.matrix_world=M
