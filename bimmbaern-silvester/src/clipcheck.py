import sys; which=sys.argv.pop(1); sys.argv=['x','.2','1','0','q']; exec(open(which).read().split("if __name__")[0])
from mathutils.bvhtree import BVHTree
dep=None; tot=dict(slide=0,other_ring=0,zero=0); n=0; worst=[]
def bv(o): return BVHTree.FromObject(o,dep)

def bvw(o):   # world space tree
    e=o.evaluated_get(dep); m=e.to_mesh(); M=o.matrix_world; t=BVHTree.FromPolygons([M@v.co for v in m.vertices],[tuple(p.vertices) for p in m.polygons]); e.to_mesh_clear(); return t
R_n='anim_n' in which; riders=[q[0] for q in st]+[EL,BA] if R_n else rs; N_=NN if R_n else NR
sol=[o for o in S.objects if o.type in('MESH','CURVE') and o.name.startswith(('slide','rail'))]; tr=None
for f in range(0,N_,3):
    update(f); bpy.context.view_layer.update(); dep=bpy.context.evaluated_depsgraph_get()
    if tr is None or R_n: tr=[bvw(o) for o in sol if not o.hide_render]; z0=[bvw(o) for o,_ in dg[1].o] if R_n else []
    vis=[(r.b.name,bvw(r.ring)) for r in riders if not r.ring.hide_render]
    for i,(nm,t) in enumerate(vis):
        n+=1; a=sum(len(t.overlap(q)) for q in tr); b=sum(len(t.overlap(q[1])) for q in vis[i+1:]); c=sum(len(t.overlap(q)) for q in z0); tot['slide']+=a>0; tot['other_ring']+=b>0; tot['zero']+=c>0
        if a+b+c: worst.append((round(f/24,2),nm,a,b,c))
print('CHECK',which,'ring poses',n,'clipping',tot); print('CASES',sorted(worst,key=lambda w:-w[2]-w[4])[:8])
