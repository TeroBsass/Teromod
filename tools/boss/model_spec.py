# Model spec for the Abyssal Sovereign. Single source of truth for Java layer + texture.
import math

# part: (name, parent, pivot(x,y,z), rot_deg(x,y,z), [cubes]) ; cube: (ox,oy,oz, w,h,d, style, flags)
# Space: vanilla entity model space (ground y=24, up is negative y, front is -z).
P=[]
def part(name,parent,pivot,rot,cubes): P.append((name,parent,pivot,rot,cubes))
part('body','root',(0,-2,0),(0,0,0),[(-5,-14,-3,10,14,6,'plate','chest')])
part('belt','body',(0,0,0),(0,0,0),[(-5.5,-3,-3.5,11,3,7,'trim','belt')])
part('mantle','body',(0,-14,0),(0,0,0),[(-8,-4,-5,16,5,10,'fur','')])
part('mantle_front','mantle',(0,0,-5),(12,0,0),[(-6,0,-1,12,9,2,'fur','')])
part('coat_back','body',(0,-12,3),(8,0,0),[(-6.5,0,0,13,18,3,'fur','')])
part('coat_side_r','body',(-5.5,-3,0),(0,0,10),[(-2,0,-3,2,11,6,'fur','')])
part('coat_side_l','body',(5.5,-3,0),(0,0,-10),[(0,0,-3,2,11,6,'fur','')])
part('head','body',(0,-14,0),(0,0,0),[(-4.5,-9,-4.5,9,9,9,'helm','eyes')])
part('crown_band','head',(0,-6,0),(0,0,0),[(-4.5,-1,-5,9,2,2,'plate','crown')])
part('crown_peak','head',(0,-8,-2),(0,0,0),[(-1.5,-5,-3,3,5,2,'trim','crest')])
part('crown_flare_r','head',(-3.5,-7,-1),(0,0,-18),[(-1,-3,-1,2,4,3,'plate','crown')])
part('crown_flare_l','head',(3.5,-7,-1),(0,0,18),[(-1,-3,-1,2,4,3,'plate','crown')])
part('faceplate','head',(0,0,0),(0,0,0),[(-3,-6,-4.5,6,5,1.5,'helm','mask')])
part('cheek_r','head',(-3,-3,-5.4),(0,0,-12),[(-1,-2,-1,2,4,2,'plate','cheek')])
part('cheek_l','head',(3,-3,-5.4),(0,0,12),[(-1,-2,-1,2,4,2,'plate','cheek')])
part('nose_guard','head',(0,-3.5,-6.1),(0,0,0),[(-1,-1.5,-0.5,2,3,1,'plate','nose')])
part('horn_r','head',(-4,-7,0),(0,0,-25),[(-1,-6,-1,2,6,2,'horn','')])
part('horn_l','head',(4,-7,0),(0,0,25),[(-1,-6,-1,2,6,2,'horn','')])
part('snout','head',(0,-3,-4),(0,0,0),[(-3,-2,-6,6,3,6,'skin','')])
part('jaw','head',(0,-1,-4),(0,0,0),[(-2.5,0,-5.5,5,2,5.5,'skin','teeth')])
for s,sx in (('r',-1),('l',1)):
    px=7*sx
    part(f'{s}_arm','body',(px,-13,0),(0,0,0),[(-2,-2,-2,4,13,4,'plate','arm'),(-3 if sx<0 else -1,-4,-3,4,4,6,'plate','pauldron')])
    part(f'{s}_forearm',f'{s}_arm',(0,11,0),(0,0,0),[(-2,0,-2,4,13,4,'plate','forearm')])
part('katana','r_forearm',(0,12,0),(90,0,0),
     [(-1,-3,-1,2,6,2,'handle',''),
      (-3.4,-4.5,-1.7,6.8,1.8,3.4,'trim','guard'),
      (-2.7,-7,-1.2,5.4,2.5,2.4,'trim','guard'),
      (-1.05,-9.5,-1.05,2.1,9,2.1,'blade','edge'),
      (-1.25,-18.5,-1.25,2.5,9,2.5,'blade','edge'),
      (-1.05,-27,-1.05,2.1,8.5,2.1,'blade','edge')])
part('katana_fuller','katana',(0,-18,-1.3),(0,0,0),[(-0.25,0,0,0.5,25,0.35,'trim','fuller')])
part('katana_tip','katana',(0,-35.5,0),(0,0,0),[(-0.85,-2,-0.85,1.7,3,1.7,'blade','tip'),(-0.55,-5,-0.55,1.1,3,1.1,'blade','tip')])
for s,sx in (('r',-1),('l',1)):
    part(f'wing_{s}','body',(2.5*sx,-12,3.5),(0,20*sx,8*sx),[(-10 if sx<0 else 0,-1,0,10,3,1,'wing','bone')])
    part(f'wing_{s}_out',f'wing_{s}',(-10 if sx<0 else 10,0.5,0),(0,0,0),[(-12 if sx<0 else 0,-1,0,12,2.5,1,'wing','bone'),(-12 if sx<0 else 0,1.5,0,12,9,0.5,'wing','mem')])
    part(f'wing_{s}_feather',f'wing_{s}',(0,2,0),(0,0,0),[(-10 if sx<0 else 0,0,0,10,9,0.5,'wing','mem')])
    part(f'{s}_leg','root',(2.6*sx,-2,0),(0,0,0),[(-2.5,0,-2.5,5,13,5,'plate','leg')])
    part(f'{s}_knee',f'{s}_leg',(0,10,-2.8),(0,0,0),[(-2.8,-2,-1.2,5.6,4,2.4,'plate','knee'),(-1,-1.5,-1.8,2,3,3.6,'trim','knee')])
    part(f'{s}_shin',f'{s}_leg',(0,13,0),(0,0,0),
         [(-2.5,0,-2.5,5,11,5,'plate','shin'),
          (-3,-0.5,-4.1,6,3,1.2,'plate','shin_guard'),
          (-2.7,3,-4.6,5.4,5,1.1,'plate','shin_guard'),
          (-2.2,8,-4.4,4.4,3,1.1,'trim','shin_guard'),
          (-3.2,9.5,-4.7,6.4,1.2,1.4,'trim','shin_guard'),
          (-3,8,-4.5,6,3,7.5,'plate','boot')])
# phase 3 dragon parts (hidden before phase 3)
for s,sx in (('r',-1),('l',1)):
    part(f'dwing_{s}','body',(3*sx,-13,4),(0,25*sx,10*sx),[(-26 if sx<0 else 0,-1.5,0,26,3,3,'horn','') ,(-26 if sx<0 else 0,1.5,1,26,17,1,'scale','mem')])
    part(f'dwing_{s}_out',f'dwing_{s}',(-26 if sx<0 else 26,0,0),(0,0,0),[(-22 if sx<0 else 0,-1,0.5,22,2,2,'horn',''),(-22 if sx<0 else 0,1,1,22,13,1,'scale','mem')])
part('tail1','body',(0,-2,3),(-8,0,0),[(-3,-3,0,6,6,10,'scale','')])
part('tail2','tail1',(0,0,10),(0,0,0),[(-2.2,-2.2,0,4.4,4.4,10,'scale','')])
part('tail3','tail2',(0,0,10),(0,0,0),[(-1.4,-1.4,0,2.8,2.8,9,'scale',''),(-0.5,-3.4,3,1,2,5,'horn','')])
HIDDEN_PHASE3={'dwing_r','dwing_l','tail1','snout','jaw','horn_r','horn_l'}

def pack_uv(size=256):
    items=[]
    for name,parent,pivot,rotation,cubes in P:
        for index,cube in enumerate(cubes):
            x,y,z,width,height,depth,style,flags=cube
            items.append((name,index,math.ceil(2*depth+2*width)+1,math.ceil(depth+height)+1))
    items.sort(key=lambda item:-item[3])
    x=y=row_height=0
    offsets={}
    for name,index,width,height in items:
        if x+width>size:
            x=0
            y+=row_height
            row_height=0
        offsets[(name,index)]=(x,y)
        x+=width
        row_height=max(row_height,height)
    if y+row_height>size:
        raise ValueError(f'UV layout exceeds {size}x{size} texture')
    return offsets

POS=pack_uv()
