"""The one-handed flail, assembled from one real photographed weapon (KB022, a wooden-hafted spiked-ball mace, re-cut from the full photo): its haft cut off at the brass band above the head,
and its spiked head as the flail's ball (a picture that turns with the chain). The chain between them is the game's live chain.
python3 photo_flail.py repo_root   (after realistic_flails.py)  -> extra/flail.png, extra/flail_ball.png, extra_photo.json"""
import sys, os, json
import numpy as np, cv2
R = sys.argv[1] if len(sys.argv) > 1 else "."
OUT = os.path.join(R, "assets_src", "swords", "extra"); SRCP = os.path.join(R, "assets_src", "swords", "_work", "hires", "KB022.png")
im = cv2.imread(SRCP, cv2.IMREAD_UNCHANGED); H = im.shape[0]; NAT = H / 0.70                       # the mace is 0.70 m long in the game
a = im[..., 3] > 40; w = a.sum(1)
head0 = int(np.nonzero(w > 60)[0][0]) - 40                                                        # a little above where the head's spikes begin
band = 592                                                                                         # just below the lower brass band
PXM_H, PXM_B = 260, 340                                                                            # atlas pixels per metre of the handle and of the ball
def crop(piece):
    ys, xs = np.nonzero(piece[..., 3] > 40); return piece[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
hand = crop(im[:band]); hs = PXM_H / NAT; hand = cv2.resize(hand, (max(4, int(hand.shape[1] * hs)), int(hand.shape[0] * hs)), interpolation=cv2.INTER_AREA)
if os.environ.get("BALL", "KA130:232") != "KB022":                                                                          # another photographed head: BALL=<id>:<first row of the head>, from the 0.70 m mace pieces
    bid, brow = os.environ.get("BALL", "KA130:232").split(":"); bim = cv2.imread(os.path.join("/tmp/cc0", "wkA" if bid.startswith("KA") else "wkB", "colour", bid + ".png"), cv2.IMREAD_UNCHANGED); im = bim; NAT = bim.shape[0] / 0.70; head0 = int(brow)
ball = im[head0:]; ys, xs = np.nonzero(ball[..., 3] > 40); ball = ball[ys.min():, xs.min():xs.max() + 1]; ball = cv2.resize(ball, (max(4, int(ball.shape[1] * PXM_B / NAT)), int(ball.shape[0] * PXM_B / NAT)), interpolation=cv2.INTER_AREA)
bw = (ball[..., 3] > 40).sum(1); cy = int(np.argmax(bw)) if os.environ.get("BALL", "KA130:232") == "KB022" else int(ball.shape[0] * .12); cx_b = float(np.mean(np.nonzero(ball[cy, :, 3] > 40)[0]))                 # the centre of the ball body: its widest row
cv2.imwrite(os.path.join(OUT, "flail.png"), hand); cv2.imwrite(os.path.join(OUT, "flail_ball.png"), ball)
cxh = float(np.mean(np.nonzero(hand[2, :, 3] > 40)[0])) if (hand[2, :, 3] > 40).any() else hand.shape[1] / 2
hl = round(hand.shape[0] / PXM_H, 3); chain, ballr = 0.32, 0.075
meta = [dict(id="flail", name="Flail", family="blunt", hands=1, lenM=round(hl + chain + ballr, 2), gripA=0.40, gripB=None, dmin=18, dmax=34, speed=0.90, cx=round(cxh, 1), risky=True, w=hand.shape[1], h=hand.shape[0], pxm=PXM_H, chainLen=chain, ballR=ballr, ballItem="flail_ball", ballK=1.0),
        dict(id="flail_ball", name="Flail ball", family="prop", hands=0, lenM=round(ball.shape[0] / PXM_B, 3), gripA=round(cy / ball.shape[0], 3), gripB=None, dmin=0, dmax=0, speed=1, cx=round(cx_b, 1), w=ball.shape[1], h=ball.shape[0], pxm=PXM_B)]
json.dump(meta, open(os.path.join(OUT, "extra_photo.json"), "w"), indent=1)
rj = os.path.join(OUT, "extra_real.json"); e = [t for t in json.load(open(rj)) if t["id"] != "flail"]; json.dump(e, open(rj, "w"), indent=1)
print("handle", hand.shape, "ball", ball.shape, "centre", round(cx_b, 1), cy, "handle %.2f m" % hl)
