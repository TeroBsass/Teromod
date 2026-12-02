import math, random, sys
from pathlib import Path
from PIL import Image
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(Path(__file__).resolve().parent))
from model_spec import P
SIZE=256
rng=random.Random(7)
def mix(a,b,t): return tuple(int(a[i]*(1-t)+b[i]*t) for i in range(3))
def clamp(c): return tuple(max(0,min(255,v)) for v in c)
PAL=dict(plate=(42,35,52),plate_hi=(112,78,139),plate_lo=(24,20,34),glow=(118,57,170),glow2=(175,116,205),
 fur_a=(92,82,112),fur_b=(69,58,88),fur_c=(48,40,66),fur_d=(28,24,40),skin=(24,18,29),skin_s=(58,35,74),
 bone=(98,83,115),bone_lo=(48,40,66),gold=(101,69,128),gold_lo=(56,43,77),blade=(69,65,82),blade_lo=(18,17,29),
 violet=(70,42,104),violet_hi=(145,91,190),violet_lo=(42,28,68),crimson=(70,42,104),crimson_hi=(145,91,190),
 muted_violet=(92,58,126),ruby=(145,91,190))
def pack():
    items=[]
    for name,par,piv,rot,cubes in P:
        for i,c in enumerate(cubes):
            ox,oy,oz,w,h,d,style,flag=c
            W=math.ceil(2*d+2*w); H=math.ceil(d+h)
            items.append([name,i,W+1,H+1,c])
    items.sort(key=lambda t:-t[3])
    x=y=0; rowh=0; pos={}
    for name,i,W,H,c in items:
        if x+W>SIZE: x=0; y+=rowh; rowh=0
        pos[(name,i)]=(x,y); x+=W; rowh=max(rowh,H)
    assert y+rowh<=SIZE,(y+rowh)
    return pos
POS=pack()
col=Image.new('RGBA',(SIZE,SIZE),(0,0,0,0)); glow=Image.new('RGBA',(SIZE,SIZE),(0,0,0,0))
C=col.load(); G=glow.load()
def put(x,y,c,g=None):
    if 0<=x<SIZE and 0<=y<SIZE:
        C[x,y]=clamp(c)+(255,)
        if g is not None: G[x,y]=clamp(g)+(255,)
def face(u,v,fw,fh,fname,style,flag):
    fw=max(1,math.ceil(fw)); fh=max(1,math.ceil(fh))
    for yy in range(fh):
        for xx in range(fw):
            c,g=paint(style,flag,fname,xx,yy,fw,fh)
            put(u+xx,v+yy,c,g)
def paint(style,flag,fname,x,y,w,h):
    edge=(x==0 or y==0 or x==w-1 or y==h-1)
    t=y/max(1,h-1)
    n=rng.random()
    g=None
    if style=='plate':
        c=mix(PAL['plate'],PAL['plate_lo'],t*0.6)
        if edge: c=mix(c,PAL['plate_hi'],0.65)
        elif (x+y)%7==0: c=mix(c,PAL['plate_hi'],0.18)
        if n<0.06: c=mix(c,PAL['plate_hi'],0.25)
        if x in (1,w-2) and y in (1,h-2): c=PAL['gold']
        if flag=='chest' and fname=='front':
            cx=w/2
            if x in (1,w-2) and 2<y<h-2: c=PAL['violet_hi']
            if y in (2,h-3) and 1<x<w-2: c=PAL['violet_hi']
            if abs(x-cx)<1.2 and 3<y<h-3: c=PAL['violet']; g=None
            diamond=abs(x-cx)+abs(y-(h*0.56))*0.55
            if diamond<2.2:
                c=PAL['violet_hi'] if diamond>1.25 else PAL['violet_lo'] if diamond>0.6 else PAL['violet_hi']
            if y in (h//2-2,h//2+2) and abs(x-cx)<=3: c=PAL['violet_hi']
            if y in (3,h-4) and x in (2,w-3): c=PAL['violet_hi']
        if flag=='pauldron' and fname=='front':
            if edge or y in (1,h-2): c=PAL['gold']
            if abs(x-w/2)<1.1 and y in (1,2): c=PAL['crimson_hi']
            if y==h//2 and x in (1,w-2): c=PAL['muted_violet']
        if flag=='crown' and fname=='front':
            if edge: c=PAL['gold']
            if x in (w//2, (w-1)//2) and y in (1, h//2): c=PAL['ruby']
        if flag=='cheek' and fname=='front':
            if edge: c=PAL['violet_lo']
            if y==1 and x==w//2: c=PAL['violet_hi']
        if flag=='shin_guard' and fname=='front':
            if y in (0,h-1) or edge: c=PAL['violet_hi']
            if abs(x-w/2)<1.4: c=PAL['violet_lo']
        if flag=='knee' and fname=='back':
            c=PAL['violet_lo']
        if flag=='knee' and fname=='front':
            if edge: c=PAL['violet_hi']
            if y in (0,h//2,h-1): c=PAL['violet_lo']
            if abs(x-w/2)<1.2 and y>0: c=PAL['violet_hi']
        if flag=='nose' and fname=='front':
            if x==w//2: c=PAL['gold']
            if y==h-2: c=PAL['crimson']
        if flag in ('arm','forearm','leg','shin') and fname in ('front','back'):
            if y in (2,h-3) and 0<x<w-1: c=PAL['gold']
            if y in (h//2,h//2-1) and x in (1,w-2): c=PAL['crimson']
            if x==w//2 and y in (4,h-5): c=PAL['muted_violet']
        if flag=='boot' and fname=='front':
            if y in (1,h-2): c=PAL['gold']
            if x==w//2 and y in (h//2,h//2-1): c=PAL['crimson_hi']
        if flag in('arm','forearm','leg','shin') and fname in('front','back') and y%6==3 and 0<x<w-1: c=mix(c,PAL['glow'],0.5); g=c if rng.random()<0.7 else None
        if flag=='pauldron' and (x+y)%5==0 and c==PAL['plate']: c=PAL['plate_hi']
        return c,g
    if style=='trim':
        c=mix(PAL['gold'],PAL['gold_lo'],t)
        if edge: c=PAL['gold_lo']
        if flag=='belt' and fname=='front' and abs(x-w/2)<1.5: c=PAL['glow']; g=c
        if flag=='belt' and fname=='front':
            cx=w//2
            if y==h//2 and abs(x-cx)<=2: c=PAL['crimson']
            if y in (1,h-2) and x in (1,w-2): c=PAL['ruby']
        if flag=='crest': c=mix(PAL['plate_hi'],PAL['plate'],t)
        return c,g
    if style=='helm':
        c=mix(PAL['plate'],PAL['plate_lo'],t*0.5)
        if edge: c=mix(c,PAL['plate_hi'],0.7)
        if flag=='mask':
            c=(35,27,39)
            if edge: c=PAL['gold_lo']
            if fname=='front':
                if y in (1,h-2): c=PAL['gold']
                if y in (h//2-1,h//2) and x in (1,w-2): c=PAL['crimson_hi']
                if x==w//2 and y in (1,2): c=PAL['ruby']
            return c,None
        if fname=='front':
            if y in (1,2) and 1<x<w-2: c=PAL['gold']
            if y==3 and x in (2,w-3): c=PAL['ruby']
            if y==h//2-1 and 1<x<w-2 and x!=w//2 and x!=w//2-1: c=PAL['glow']; g=PAL['glow']
            if y==h//2 and 1<x<w-2 and x not in (w//2,w//2-1): c=PAL['glow2']; g=PAL['glow2']
            if y>=h-2 and 1<x<w-2: c=PAL['plate_lo']
        return c,g
    if style=='fur':
        k=(x*7+(x//2)*3)%5
        base=[PAL['fur_a'],PAL['fur_b'],PAL['fur_a'],PAL['fur_c'],PAL['fur_b']][k]
        c=mix(base,PAL['fur_d'],min(1,t*0.9+(0.15 if (y+x)%3==0 else 0)))
        if y%4==3: c=mix(c,PAL['fur_d'],0.35)
        if fname=='front' and x in (0,w-1) and y>2: c=PAL['gold'] if y%4==0 else c
        if fname=='front' and y in (1,h-2) and x%3==1: c=PAL['gold']
        if n<0.05: c=mix(c,PAL['bone'],0.25)
        return c,None
    if style=='skin':
        c=PAL['skin']
        if n<0.1: c=PAL['skin_s']
        if flag=='teeth' and fname=='front' and y==0 and x%2==0: c=PAL['bone']
        return c,None
    if style=='horn':
        c=mix(PAL['bone'],PAL['bone_lo'],t)
        if edge: c=PAL['bone_lo']
        if fname=='front' and y<h*0.25 and (x+y)%3==0: c=PAL['gold']
        return c,None
    if style=='handle':
        c=(19,20,25) if (x+y)%2 else PAL['gold_lo']
        return c,None
    if style=='gold':
        return mix(PAL['gold'],PAL['gold_lo'],0.0 if not edge else 1.0),None
    if style=='blade':
        c=mix(PAL['blade'],PAL['blade_lo'],0.0)
        if fname in('front','back') and x==w//2: c=PAL['blade_lo']
        if edge: c=PAL['violet_lo']; g=PAL['violet_lo']
        if fname in ('front','back') and y==1 and x==w//2: c=PAL['violet_hi']
        if fname in ('front','back') and 1<y<h-1 and abs(x-w/2)<0.8: c=mix(PAL['blade'],PAL['violet'],0.22)
        if flag=='tip' and y==h-1: c=PAL['violet_hi']
        return c,g
    if style=='wing':
        c=mix((26,16,46),(52,30,88),t)
        if flag=='bone': c=mix(PAL['gold'],PAL['gold_lo'],t*0.7)
        elif (x*2+y)%6==0 or (x-y)%9==0:
            c=PAL['muted_violet'] if (x+y)%2 else PAL['crimson_hi']
            g=None
        if edge and flag!='bone': c=mix(c,PAL['plate_hi'],0.5)
        return c,g
    if style=='scale':
        rowo=(y//3)%2*2
        u=(x+rowo)%4; v=y%3
        c=[PAL['plate_hi'],PAL['plate'],PAL['plate_lo']][v]
        if u in(0,3): c=mix(c,PAL['plate_lo'],0.5)
        if v==1 and u in(1,2) and (x//4+y//3)%4==0: c=PAL['gold']
        if fname=='front' and (x+y)%11==0: c=PAL['crimson']
        return c,g
    return (255,0,255),None
for name,par,piv,rot,cubes in P:
    for i,c in enumerate(cubes):
        ox,oy,oz,w,h,d,style,flag=c
        u,v=POS[(name,i)]
        wi=math.ceil(w); hi=math.ceil(h); di=math.ceil(d)
        face(u+di,v,wi,di,'top',style,flag)
        face(u+di+wi,v,wi,di,'bottom',style,flag)
        face(u,v+di,di,hi,'right',style,flag)
        face(u+di,v+di,wi,hi,'front',style,flag)
        face(u+di+wi,v+di,di,hi,'left',style,flag)
        face(u+2*di+wi,v+di,wi,hi,'back',style,flag)
OUT=ROOT/'src'/'main'/'resources'/'assets'/'teromod'/'textures'/'entity'
OUT.mkdir(parents=True,exist_ok=True)
col.save(OUT/'abyssal_sovereign.png'); glow.save(OUT/'abyssal_sovereign_glow.png')
# Java layer
lines=[]
for name,par,piv,rot,cubes in P:
    cb=''
    for i,c in enumerate(cubes):
        ox,oy,oz,w,h,d,style,flag=c
        u,v=POS[(name,i)]
        cb+=f'.texOffs({u}, {v}).addBox({ox}F, {oy}F, {oz}F, {w}F, {h}F, {d}F)'
    rx,ry,rz=[f'{math.radians(a):.5f}F' for a in rot]
    pose=f'PartPose.offsetAndRotation({piv[0]}F, {piv[1]}F, {piv[2]}F, {rx}, {ry}, {rz})'
    pv='root' if par=='root' else f'parts.get("{par}")'
    lines.append(f'        parts.put("{name}", {pv}.addOrReplaceChild("{name}", CubeListBuilder.create(){cb}, {pose}));')
java='''package com.tero.teromod.boss;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERATED from tools/boss/model_spec.py - edit the spec and regenerate, or edit by hand. */
public final class SovereignLayer {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Map<String, PartDefinition> parts = new HashMap<>();
'''+'\n'.join(lines)+f'''
        return LayerDefinition.create(mesh, {SIZE}, {SIZE});
    }}

    private SovereignLayer() {{
    }}
}}
'''
LAYER=ROOT/'src'/'main'/'java'/'com'/'tero'/'teromod'/'boss'
LAYER.mkdir(parents=True,exist_ok=True)
(LAYER/'SovereignLayer.java').write_text(java,encoding='utf-8')
print('parts',len(P),'ok')
