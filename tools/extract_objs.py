# copies the pictures of the game's sprite objects (cannon balls, the explosion puff) next to the other art and adds them to res/art/index.json as OBJ_ART
import json, shutil
from PIL import Image
g = json.load(open('/home/claude/cannon_pool/game.json'))
idx = json.load(open('/home/claude/jv/res/art/index.json')); idx['OBJ_ART'] = {}
for o in g['objects']:
    if o['name'].startswith('Ball') or o['name'] == 'Boom':
        s = o['animations'][0]['directions'][0]['sprites'][0]; f = s['image']
        shutil.copy('/home/claude/cannon_pool/' + f, '/home/claude/jv/res/art/OBJ_' + f)
        w, h = Image.open('/home/claude/cannon_pool/' + f).size; op = s['originPoint']
        idx['OBJ_ART'][o['name']] = {'w': w, 'h': h, 'ox': op['x'], 'oy': op['y'], 'file': 'OBJ_' + f}
json.dump(idx, open('/home/claude/jv/res/art/index.json', 'w'))
print(list(idx['OBJ_ART']))
