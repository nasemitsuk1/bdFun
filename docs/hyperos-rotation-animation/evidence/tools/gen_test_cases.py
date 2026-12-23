import sys
sys.path.insert(0, r"D:\work\.toolchain\downloads\rot-research")
from sim_rotation import *
rot=SpringInterpolator(0.93,0.36)
cases=[]
for pair in [(0,1),(1,0),(0,3),(3,0)]:
  for typ in [1,2,3,4,5]:
    for layer in [1,2]:
      for p in [0.25,0.5,0.75]:
        cases.append((pair,typ,layer,p))
for pair in [(1,2),(2,3),(2,1),(3,2)]:
  for typ in [1,5]:
    for layer in [1,2]:
      for p in [0.25,0.5,0.75]:
        cases.append((pair,typ,layer,p))
for pair,typ,layer,p in cases:
  a=RotateAnim(1220,2656,pair[0],pair[1],typ,layer,status_bar=120)
  s=a.apply(rot.get_interpolation(p))
  print(f'RobotCase({pair[0]}, {pair[1]}, {typ}, {layer}, {p}, {s["rotation"]:.4f}, {s["tx"]:.3f}, {s["ty"]:.3f}, {s["sx"]:.5f}, {s["sy"]:.5f}, {s["clip"][0]}, {s["clip"][1]}, {s["clip"][2]}, {s["clip"][3]}),')
