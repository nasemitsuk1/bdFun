import numpy as np, math
class MIUI:
  def __init__(self,damping,response):
    self.zeta=damping; self.response=response
    self.mass=np.float32(1.0); self.omega=2*math.pi/response
    k=self.omega*self.omega*self.mass; c=self.zeta*2*self.omega*self.mass
    self.p=c/self.mass; self.q=k/self.mass; self.star=1.0
    self.alpha=-self.p/2; self.beta=math.sqrt(4*self.q-self.p*self.p)/2
    self.c1=-1.0; self.c2=(0.0-self.alpha*-1.0)/self.beta
    tr=np.float32(0.0)
    while True:
      tr=np.float32(tr+np.float32(0.001))
      x=self.x(tr); dx=self.dx(tr)
      if abs(x-1.0)<=5e-4 and dx<=5e-4: break
    print("break tr repr", repr(float(tr)), "iters", round(float(tr)/0.001))
    self.duration=int(float(tr)*1000.0)
    self.input_scale=np.float32(self.duration/1000.0)
  def x(self,t):
    t=float(np.float32(t))
    return math.exp(self.alpha*t)*(self.c1*math.cos(self.beta*t)+self.c2*math.sin(self.beta*t))+1.0
  def dx(self,t):
    t=float(np.float32(t)); a=self.alpha; b=self.beta
    return math.exp(a*t)*((self.c1*a+self.c2*b)*math.cos(b*t)+(self.c2*a-self.c1*b)*math.sin(b*t))
  def gi(self,inp):
    if inp==1.0: return 1.0
    t=np.float32(self.input_scale*np.float32(inp))
    return np.float32(self.x(t))
for d,r in [(0.93,0.36),(0.95,0.15)]:
  m=MIUI(d,r); print("dur",m.duration,"inputScale",float(m.input_scale))
  for p in [0.05,0.1,0.2,0.25,0.3,0.5,0.75,0.9,1.0]: print(p, repr(float(m.gi(np.float32(p)))))
