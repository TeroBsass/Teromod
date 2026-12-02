# Model spec for the Abyssal Sovereign. Single source of truth for Java layer + texture.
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
part('head','body',(0,-14,0),(0,0,0),[(-4,-8,-4,8,8,8,'helm','eyes'),(-1,-11,-5,2,3,10,'trim','crest')])
part('horn_r','head',(-4,-7,0),(0,0,-25),[(-1,-6,-1,2,6,2,'horn','')])
part('horn_l','head',(4,-7,0),(0,0,25),[(-1,-6,-1,2,6,2,'horn','')])
part('snout','head',(0,-3,-4),(0,0,0),[(-3,-2,-6,6,3,6,'skin','')])
part('jaw','head',(0,-1,-4),(0,0,0),[(-2.5,0,-5.5,5,2,5.5,'skin','teeth')])
for s,sx in (('r',-1),('l',1)):
    px=7*sx
    part(f'{s}_arm','body',(px,-13,0),(0,0,0),[(-2,-2,-2,4,13,4,'plate','arm'),(-3 if sx<0 else -1,-4,-3,4,4,6,'plate','pauldron')])
    part(f'{s}_forearm',f'{s}_arm',(0,11,0),(0,0,0),[(-2,0,-2,4,13,4,'plate','forearm')])
part('katana','r_forearm',(0,12,0),(90,0,0),[(-1,-3,-1,2,6,2,'handle',''),(-3,-4.5,-1.5,6,1.5,3,'gold',''),(-0.5,-30,-1,1,25.5,2,'blade','edge')])
for s,sx in (('r',-1),('l',1)):
    part(f'wing_{s}','body',(2.5*sx,-12,3.5),(0,20*sx,8*sx),[(-10 if sx<0 else 0,-1,0,10,3,1,'wing','bone')])
    part(f'wing_{s}_out',f'wing_{s}',(-10 if sx<0 else 10,0.5,0),(0,0,0),[(-12 if sx<0 else 0,-1,0,12,2.5,1,'wing','bone'),(-12 if sx<0 else 0,1.5,0,12,9,0.5,'wing','mem')])
    part(f'wing_{s}_feather',f'wing_{s}',(0,2,0),(0,0,0),[(-10 if sx<0 else 0,0,0,10,9,0.5,'wing','mem')])
    part(f'{s}_leg','root',(2.6*sx,-2,0),(0,0,0),[(-2.5,0,-2.5,5,13,5,'plate','leg')])
    part(f'{s}_shin',f'{s}_leg',(0,13,0),(0,0,0),[(-2.5,0,-2.5,5,11,5,'plate','shin'),(-3,8,-4.5,6,3,7.5,'plate','boot')])
# phase 3 dragon parts (hidden before phase 3)
for s,sx in (('r',-1),('l',1)):
    part(f'dwing_{s}','body',(3*sx,-13,4),(0,25*sx,10*sx),[(-26 if sx<0 else 0,-1.5,0,26,3,3,'horn','') ,(-26 if sx<0 else 0,1.5,1,26,17,1,'scale','mem')])
    part(f'dwing_{s}_out',f'dwing_{s}',(-26 if sx<0 else 26,0,0),(0,0,0),[(-22 if sx<0 else 0,-1,0.5,22,2,2,'horn',''),(-22 if sx<0 else 0,1,1,22,13,1,'scale','mem')])
part('tail1','body',(0,-2,3),(-8,0,0),[(-3,-3,0,6,6,10,'scale','')])
part('tail2','tail1',(0,0,10),(0,0,0),[(-2.2,-2.2,0,4.4,4.4,10,'scale','')])
part('tail3','tail2',(0,0,10),(0,0,0),[(-1.4,-1.4,0,2.8,2.8,9,'scale',''),(-0.5,-3.4,3,1,2,5,'horn','')])
HIDDEN_PHASE3={'dwing_r','dwing_l','tail1','snout','jaw','horn_r','horn_l'}
