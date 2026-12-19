import json, math
def band(p0, p1, hw):
    dx, dy = p1[0]-p0[0], p1[1]-p0[1]; n = math.hypot(dx, dy); nx, ny = -dy/n*hw, dx/n*hw
    return [[p0[0]+nx,p0[1]+ny],[p1[0]+nx,p1[1]+ny],[p1[0]-nx,p1[1]-ny],[p0[0]-nx,p0[1]-ny]]
NECK = [[.40,0],[.82,0],[.82,.24],[.66,.52],[.54,.30],[.42,.14]]
def left(sash_y): return [[0,0],[.45,0],[.60,.5],[.58,sash_y],[0,sash_y]] if sash_y < 1 else [[0,0],[.45,0],[.60,.5],[.58,1],[0,1]]
RIGHT = [[.80,.22],[.93,.24],[.96,.86],[.80,.80]]
d = {}
def piece(n, strap, hw, sash, sash_full=False, right=True, vest_y=1.0):
    v = {'only': [left(vest_y)] + ([RIGHT] if right else []), 'keep': ([band(*strap, hw)] if strap else []) + [NECK]}
    sa = {'only': [sash], 'keep': []}
    if sash_full: v['only'] = [left(vest_y)]
    d[n] = {'vest': v, 'sash': sa}
box = lambda x0,y0,x1,y1: [[x0,y0],[x1,y0],[x1,y1],[x0,y1]]
piece('ch3', ((.33,.12),(.94,.78)), .055, box(.58,.74,.84,.93))
piece('ch0', ((.36,.10),(.93,.83)), .06, box(.05,.76,.90,.99), right=False, vest_y=.76)
piece('ch2', ((.36,.09),(.95,.80)), .06, box(.52,.80,.86,.93))
piece('ch4', ((.33,.08),(.95,.78)), .06, box(.55,.78,.90,.94), right=False)
piece('ch5', ((.40,.12),(.90,.75)), .06, box(.52,.80,.80,.93), right=False)
piece('ch6', None, 0, box(.58,.78,.86,.93))
piece('ch7', None, 0, box(.58,.80,.88,.94))
piece('captain', ((.42,.10),(.96,.74)), .06, box(.60,.78,.92,.93), right=False)
json.dump(d, open('lasso.json', 'w'))
