"""The one-handed flail made of real photographed parts: the slim haft of the mace KB022, and from the morning star KB012 its round spiked iron ball and heavy forged iron links (both re-cut from the full photos):
  flail.png        the haft (handle)             flail_ball.png   the spiked ball with its eye-bolt (a picture that turns with the chain)
  chain_link.png   one real forged link, cut out of the photo and straightened (the game draws it along the live chain, narrowed on every second link so they look interlocked)
python3 photo_flail.py repo_root    (after realistic_flails.py; first: hires_recut.py repo /tmp/cc0/wkB /tmp/cc0/wkB/plates_layout.json KB012)"""
import sys, os, json
import numpy as np, cv2
R = sys.argv[1] if len(sys.argv) > 1 else "."
OUT = os.path.join(R, "assets_src", "swords", "extra"); im = cv2.imread(os.path.join(R, "assets_src", "swords", "_work", "hires", "KB012.png"), cv2.IMREAD_UNCHANGED)
NAT = 1120.0                                                                      # photo pixels per metre: the stick is about 0.6 m long, the ball about 11 cm across
rgb = im[..., :3].astype(np.float32); lum = rgb.mean(2); alpha = (im[..., 3] > 40)
def smooth(x, lo, hi): return np.clip((x - lo) / (hi - lo), 0, 1)
def tight(p):
    ys, xs = np.nonzero(p[..., 3] > 40); return p[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
def scaled(p, pxm): s = pxm / NAT; return cv2.resize(p, (max(3, int(round(p.shape[1] * s))), max(3, int(round(p.shape[0] * s)))), interpolation=cv2.INTER_AREA)
# the handle: KB022's slim wooden haft with its brass bands (a second photographed mace, 0.70 m long), cut just below the lower band; KB012's own stick is a stubby, thick branch
h22 = cv2.imread(os.path.join(R, "assets_src", "swords", "_work", "hires", "KB022.png"), cv2.IMREAD_UNCHANGED); stick = tight(h22[:592]); NAT_H = h22.shape[0] / 0.70
# the ball and its eye-bolt: dark iron, rows 322..472, left of the stick
bl = im.copy(); bl[..., 3] = (alpha & (np.arange(im.shape[1])[None, :] < 135) & (lum < 150)).astype(np.uint8) * 255; bl = bl[322:474]; bl[..., 3] = cv2.GaussianBlur(bl[..., 3], (0, 0), .8)
ball = tight(bl)
# one link: turn the photo so the first link stands upright, then cut it with its hole open (iron is dark, the background pale)
cx, cy, ang = 82.0, 518.0, 30.0
M = cv2.getRotationMatrix2D((cx, cy), -ang, 1.0); rot = cv2.warpAffine(im, M, (im.shape[1], im.shape[0]), flags=cv2.INTER_CUBIC)
PITCH, FEA = 65, 14                                                                       # one pitch of the chain (every link is the same); 14 more rows at each end that fade out, so neighbouring pictures overlap and blend with no cut edge
lk = rot[496 - FEA:496 + PITCH + FEA, 46:119].copy(); l2 = lk[..., :3].astype(np.float32).mean(2)
al = smooth(122 - l2, 0, 30) * (lk[..., 3] > 30); fade = np.ones(len(lk), np.float32); fade[:FEA] = np.linspace(0, 1, FEA); fade[-FEA:] = np.linspace(1, 0, FEA); lk[..., 3] = (al * fade[:, None] * 255).astype(np.uint8)
PXM_H, PXM_B, PXM_L = 260, 300, 560
hand = cv2.resize(stick, (max(3, int(round(stick.shape[1] * PXM_H / NAT_H))), int(round(stick.shape[0] * PXM_H / NAT_H))), interpolation=cv2.INTER_AREA); ballp = scaled(ball, PXM_B); link = scaled(lk, PXM_L); fea_px = FEA * PXM_L / NAT; pitch_px = PITCH * PXM_L / NAT
cv2.imwrite(os.path.join(OUT, "flail.png"), hand); cv2.imwrite(os.path.join(OUT, "flail_ball.png"), ballp); cv2.imwrite(os.path.join(OUT, "chain_link.png"), link)
bys, bxs = np.nonzero(ball[..., 3] > 40); stem_x = float(np.mean(np.nonzero(ball[-6:, :, 3] > 40)[1])) * PXM_B / NAT           # where the eye-bolt ends: the chain hangs from here
cxh = float(np.mean(np.nonzero(hand[3, :, 3] > 40)[0])); hl = round(hand.shape[0] / PXM_H, 3); chain, ballr = 0.30, 0.06
meta = [dict(id="flail", name="Flail", family="blunt", hands=1, lenM=round(hl + chain + ballr, 2), gripA=0.40, gripB=None, dmin=18, dmax=34, speed=0.90, cx=round(cxh, 1), risky=True, w=hand.shape[1], h=hand.shape[0], pxm=PXM_H, chainLen=chain, ballR=ballr, ballItem="flail_ball", ballK=1.0, linkItem="chain_link"),
        dict(id="flail_ball", name="Flail ball", family="prop", hands=0, lenM=round(ballp.shape[0] / PXM_B, 3), gripA=0.985, gripB=None, dmin=0, dmax=0, speed=1, cx=round(stem_x, 1), w=ballp.shape[1], h=ballp.shape[0], pxm=PXM_B, ballUp=True),
        dict(id="chain_link", name="Chain link", family="prop", hands=0, lenM=round(pitch_px / PXM_L, 4), gripA=round(fea_px / link.shape[0], 4), gripB=None, dmin=0, dmax=0, speed=1, cx=round((82 - 46) * PXM_L / NAT, 1), w=link.shape[1], h=link.shape[0], pxm=PXM_L)]
json.dump(meta, open(os.path.join(OUT, "extra_photo.json"), "w"), indent=1)
rj = os.path.join(OUT, "extra_real.json"); e = [t for t in json.load(open(rj)) if t["id"] != "flail"]; json.dump(e, open(rj, "w"), indent=1)
print("stick", hand.shape, "ball", ballp.shape, "link", link.shape)
