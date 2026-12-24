import math
DROP=2.5; HIT=12.5; TR=14.25; NR=int(TR*24)
P=dict(gold=(210,250,430),pink2=(900,200,420),blue=(560,120,340),teal=(90,800,420),copper=(985,760,480),pearl2=(610,900,200),green=(330,640,270))
BU=[]   # t, kind, x, y, d, gain
def add(t,k,dx=0,dy=0,s=1,g=1,k2=None): x,y,d=P[k]; BU.append((t,k2 or k,x+dx,y+dy,d*s,g))
for t,k in ((0,'gold'),(0,'pink2'),(.12,'blue'),(.35,'teal'),(.5,'copper'),(.75,'pearl2'),(1,'green')): add(DROP+t,k,s=1.08)
add(4.0,'blue',-330,60,1.1,k2='cyan'); add(4.5,'pink2',-20,30,1.1,k2='red'); add(5.0,'gold',30,-20,k2='gold2'); add(5.25,'teal',20,40,k2='blue2'); add(5.5,'copper',-20,-30,k2='gold'); add(6.0,'blue',60,-20,1.1,k2='pink'); add(6.5,'pearl2',-40,-60,1.2,k2='green'); add(6.5,'gold',-60,20,k2='teal')
add(7.0,'pink2',10,20,k2='copper'); add(7.5,'teal',-10,-60,k2='pink2'); add(7.75,'copper',10,30,k2='blue3'); add(8.0,'blue',-60,10,k2='gold'); add(8.5,'gold',20,30,k2='red'); add(9.0,'pink2',-10,-20,k2='blue2'); add(9.25,'pearl2',30,-40,1.2,k2='goldb'); add(9.5,'teal',20,0,k2='green'); add(10.0,'copper',0,-20,k2='pink2'); add(10.25,'blue',20,0,k2='teal'); add(10.5,'gold',0,0,k2='gold2'); add(11,'pink2'); add(11.5,'teal',0,0,1,k2='cyan'); add(11.75,'pearl2',0,0,1.1)
for t,k in ((0,'gold'),(0,'pink2'),(0,'blue'),(.1,'teal'),(.1,'copper'),(.3,'pearl2'),(.4,'green')): add(HIT+t,k,s=1.12,g=1.1)
add(HIT+.62,'blue',-300,-40,1.0,k2='cyan'); add(HIT+.75,'pink2',-30,40,1.0,k2='gold2'); add(HIT+.9,'teal',30,-30,k2='green'); add(HIT+1.0,'gold',20,-10,1.1); add(HIT+1.05,'copper',10,-30,1.1,k2='pink2'); add(HIT+1.15,'blue',10,0,1.1)
def env(a): return 0 if a<0 else min(1,a/.06)*(1.35*math.exp(-a*5)+math.exp(-(max(a-.7,0)/.65)**2))
def flash(t): return sum(g*max(0,math.exp(-(t-b)*6))*(d/430) for b,k,x,y,d,g in BU if 0<=t-b<1)
