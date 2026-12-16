"""Tune the colour-vision correction matrices for HoDoWo (#220 protanopia,
#221 deuteranopia, #222 tritanopia).

Reproduces ColourVisionMatrix.PROTANOPIA_, DEUTERANOPIA_ and TRITANOPIA_CORRECTION.
Run: python3 tune_correction.py [protanopia|deuteranopia|tritanopia]  (default protanopia, needs numpy).
Pipeline evaluated, as on the phone:
  app colour (sRGB) -> filter matrix on sRGB values, clamped (GPU ColorMatrix)
  -> what the viewer sees: Machado 2009 simulation in linear RGB
  -> CIELAB -> CIEDE2000 between the two colours of each pair.

Search over 3x3 matrices whose rows sum to 1 (white and greys unchanged):
- maximise the weakest app pair (PAIRS, and STATUS_PAIRS for deuteranopia) plus the
  10th percentile of generic confusion pairs for that deficiency (Ishihara-like);
- keep WCAG AA for text (TEXT) and for every pair of the contrast audit (#228,
  contrast_pairs.json, written by ContrastAuditTest: 4.5:1 text, 3:1 icons and borders),
  never make a PAIRS or GUARD_PAIRS pair worse than no filter,
  brand drift <= 8 and mean ColorChecker drift <= 8 dE2000, coefficients within ±1.25.
"""
import json
import pathlib
import sys
import numpy as np

# Machado, Oliveira & Fernandes (2009) at full severity, as in ColourVisionMatrix.
SIMULATIONS = {
    'protanopia': np.array([[0.152286, 1.052583, -0.204868],
                            [0.114503, 0.786281, 0.099216],
                            [-0.003882, -0.048116, 1.051998]]),
    'deuteranopia': np.array([[0.367322, 0.860646, -0.227968],
                              [0.280085, 0.672501, 0.047413],
                              [-0.011820, 0.042940, 0.968881]]),
    'tritanopia': np.array([[1.255528, -0.076749, -0.178779],
                            [-0.078411, 0.930809, 0.147602],
                            [0.004733, 0.691367, 0.303900]]),
}
# Seed of the confusion pairs: the issue number, so each result is reproducible.
SEEDS = {'protanopia': 220, 'deuteranopia': 221, 'tritanopia': 222}
DEFICIENCY = sys.argv[1] if len(sys.argv) > 1 else 'protanopia'
if DEFICIENCY not in SIMULATIONS:
    sys.exit(f'usage: tune_correction.py [{"|".join(SIMULATIONS)}]')
SIM = SIMULATIONS[DEFICIENCY]
I = np.eye(3)

def hexrgb(h):
    h = h.lstrip('#'); return np.array([int(h[i:i+2], 16) / 255 for i in (0, 2, 4)])

def lin(c): c = np.asarray(c); return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
def unlin(c): c = np.clip(c, 0, 1); return np.where(c <= 0.0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - 0.055)

M_XYZ = np.array([[0.4124, 0.3576, 0.1805], [0.2126, 0.7152, 0.0722], [0.0193, 0.1192, 0.9505]])
WHITE = M_XYZ @ np.ones(3)

def lab(srgb):
    xyz = M_XYZ @ lin(srgb) / WHITE
    f = np.where(xyz > (6/29) ** 3, np.cbrt(xyz), xyz / (3 * (6/29) ** 2) + 4/29)
    return np.array([116 * f[1] - 16, 500 * (f[0] - f[1]), 200 * (f[1] - f[2])])

def de2000(l1, l2):
    L1, a1, b1 = l1; L2, a2, b2 = l2
    C1, C2 = np.hypot(a1, b1), np.hypot(a2, b2); Cb = (C1 + C2) / 2
    G = 0.5 * (1 - np.sqrt(Cb**7 / (Cb**7 + 25**7)))
    a1p, a2p = (1 + G) * a1, (1 + G) * a2
    C1p, C2p = np.hypot(a1p, b1), np.hypot(a2p, b2)
    h1p, h2p = np.degrees(np.arctan2(b1, a1p)) % 360, np.degrees(np.arctan2(b2, a2p)) % 360
    dLp, dCp = L2 - L1, C2p - C1p
    dh = h2p - h1p
    if C1p * C2p == 0: dh = 0
    elif dh > 180: dh -= 360
    elif dh < -180: dh += 360
    dHp = 2 * np.sqrt(C1p * C2p) * np.sin(np.radians(dh / 2))
    Lbp, Cbp = (L1 + L2) / 2, (C1p + C2p) / 2
    hs = h1p + h2p
    if C1p * C2p == 0: hbp = hs
    elif abs(h1p - h2p) <= 180: hbp = hs / 2
    else: hbp = (hs + 360) / 2 if hs < 360 else (hs - 360) / 2
    T = 1 - .17*np.cos(np.radians(hbp-30)) + .24*np.cos(np.radians(2*hbp)) + .32*np.cos(np.radians(3*hbp+6)) - .20*np.cos(np.radians(4*hbp-63))
    dth = 30 * np.exp(-((hbp - 275) / 25) ** 2)
    Rc = 2 * np.sqrt(Cbp**7 / (Cbp**7 + 25**7))
    Sl = 1 + .015 * (Lbp - 50)**2 / np.sqrt(20 + (Lbp - 50)**2)
    Sc, Sh = 1 + .045 * Cbp, 1 + .015 * Cbp * T
    Rt = -np.sin(np.radians(2 * dth)) * Rc
    return np.sqrt((dLp/Sl)**2 + (dCp/Sc)**2 + (dHp/Sh)**2 + Rt*(dCp/Sc)*(dHp/Sh))

def seen(srgb, filt):
    filtered = np.clip(filt @ srgb, 0, 1) if filt is not None else srgb
    return unlin(SIM @ lin(filtered))

def lum(srgb): return float(np.dot([0.2126, 0.7152, 0.0722], lin(srgb)))
def contrast(a, b): la, lb = sorted([lum(a), lum(b)]); return (lb + 0.05) / (la + 0.05)

def daltonise(a, b):
    shift = np.array([[0, 0, 0], [a, 1, 0], [b, 0, 1]])
    return I + shift @ (I - SIM)

# #219's blue/yellow daltonisation (ColourVisionMatrix.BLUE_YELLOW_SHIFT), the baseline for tritanopia.
def daltonise_blue_yellow():
    shift = np.array([[1, 0, 0.7], [0, 1, 0.7], [0, 0, 0]])
    return I + shift @ (I - SIM)

# The app's real pairs that a protanope or deuteranope must tell apart (Palette.kt, ExtendedColors.kt).
PAIRS = {
    'error/success light':   ('#BA1A1A', '#1B8A3A'),
    'error/success dark':    ('#FFB4AB', '#7DDC93'),
    'errorCont/success light': ('#FFDAD6', '#1B8A3A'),
    'dial/display light':    ('#E65100', '#2E7D32'),
    'dial/display dark':     ('#FFB74D', '#A5D6A7'),
    'button/switch light':   ('#1976D2', '#8E24AA'),
    'button/switch dark':    ('#90CAF9', '#CE93D8'),
    # An error must also stand out from neutral text and outlines (a red outline
    # next to grey ones, error text under normal text).
    'error/outline light':   ('#BA1A1A', '#5E666F'),
    'error/onSurfaceVar light': ('#BA1A1A', '#3F4850'),
    'error/onSurfaceVar dark':  ('#FFB4AB', '#BFC7D2'),
    'error/onSurface dark':  ('#FFB4AB', '#DDE3EE'),
}
# #221 also asks for the orange warning (tertiary) against error and success.
# Deuteranopia only, so the protanopia result of #220 is reproduced unchanged.
# STATUS_PAIRS are maximised with PAIRS but may end below their unfiltered value
# (warning/error dark: 14.0 without filter; insisting on it costs error/success half
# its gain). GUARD_PAIRS are never made worse but not maximised: warning/error light
# (#825100 against #BA1A1A) is nearly one colour for everyone and would pull every
# other pair down.
STATUS_PAIRS, GUARD_PAIRS = {}, {}
if DEFICIENCY == 'deuteranopia':
    STATUS_PAIRS = {
        'warning/success light': ('#825100', '#1B8A3A'),
        'warning/error dark':    ('#FFB95F', '#FFB4AB'),
        'warning/success dark':  ('#FFB95F', '#7DDC93'),
    }
    GUARD_PAIRS = {'warning/error light': ('#825100', '#BA1A1A')}

# Deuteranopia: floors kept from #221 now that the contrast audit (#228) constrains the
# search. Warning/error dark may not fall below the #221 result, and the filter must stay
# visibly different from the protanopia one on the status colours (DeuteranopiaFilterTest).
WARNING_ERROR_DARK_FLOOR = 8.6
PROTANOPIA_TUNED = np.array([[0.5337, 0.0444, 0.4219],
                             [0.2424, 0.7698, -0.0122],
                             [-0.5959, 0.7837, 0.8122]])
STATUS_COLOURS = ['#BA1A1A', '#1B8A3A', '#825100', '#FFB4AB', '#7DDC93', '#FFB95F']
MIN_DIFFERENCE_FROM_PROTANOPIA = 6.0
# Text that must stay readable (foreground, background): WCAG AA 4.5:1.
TEXT = {
    'error on white':        ('#BA1A1A', '#FFFFFF'),
    'success on white':      ('#1B8A3A', '#FFFFFF'),
    'onErrorCont on errCont':('#93000A', '#FFDAD6'),
    'error on dark surface': ('#FFB4AB', '#141218'),
    'success on dark surface':('#7DDC93', '#141218'),
    'white on brand':        ('#FFFFFF', '#583AE2'),
}
if DEFICIENCY == 'deuteranopia':
    TEXT.update({
        'warning on light surface': ('#825100', '#F8F9FF'),
        'warning on dark surface':  ('#FFB95F', '#0E141B'),
    })

# Tritanopia (#222) confuses blue with green and violet with grey, not red with green,
# so it has its own pairs. Links, the verified partner name and the sponsored label
# are the brand violet (primary), which in the dark theme is a pale lavender that a
# tritanope sees as the grey of body text. PAIRS are maximised and never made worse;
# GUARD_PAIRS are only never made worse: most are already clear to a tritanope, and
# the last four cannot be pulled apart by any matrix that keeps the rest (lavender
# link against grey text in the dark theme reaches ~12 only by bringing the light
# panel's blue button and purple switch from 52 down to 24). Maximising them kept
# the search at the identity. Those rely on the link underline and icons (#229).
if DEFICIENCY == 'tritanopia':
    PAIRS = {
        'link/onSurface light':     ('#583AE2', '#0B1C30'),
        'link/onSurfaceVar light':  ('#583AE2', '#3F4850'),
        'success/link light':       ('#146E35', '#583AE2'),
        'button/display light':     ('#1976D2', '#2E7D32'),
        'button/display dark':      ('#90CAF9', '#A5D6A7'),
        'dial/switch dark':         ('#FFB74D', '#CE93D8'),
        'warning/error light':      ('#825100', '#BA1A1A'),
        'error/link dark':          ('#FFB4AB', '#C8BFFF'),
    }
    STATUS_PAIRS = {}
    GUARD_PAIRS = {
        'sponsored label/strip light': ('#FFDDB8', '#583AE2'),
        'discount badge/surface':      ('#FFDDB8', '#F8F9FF'),
        'star/onSurfaceVar light':     ('#966000', '#3F4850'),
        'warning/link light':          ('#825100', '#583AE2'),
        'warning/success light':       ('#825100', '#146E35'),
        'error/link light':            ('#BA1A1A', '#583AE2'),
        'button/switch light':         ('#1976D2', '#8E24AA'),
        'primaryFixed/surface':        ('#E5DEFF', '#F8F9FF'),
        'secondaryContainer/surface':  ('#DAE2FD', '#F8F9FF'),
        'link/onSurface dark':         ('#C8BFFF', '#DDE3EE'),
        'link/onSurfaceVar dark':      ('#C8BFFF', '#BFC7D2'),
        'warning/error dark':          ('#FFB95F', '#FFB4AB'),
        'success/button dark':         ('#7DDC93', '#90CAF9'),
    }
    TEXT = {
        'link on light surface':    ('#583AE2', '#F8F9FF'),
        'link on dark surface':     ('#C8BFFF', '#0E141B'),
        'sponsored on strip light': ('#FFDDB8', '#583AE2'),
        'sponsored on strip dark':  ('#E5DEFF', '#4126C9'),
        'discount badge':           ('#2A1700', '#FFDDB8'),
        'white on brand':           ('#FFFFFF', '#583AE2'),
        'error on white':           ('#BA1A1A', '#FFFFFF'),
        'success on white':         ('#146E35', '#FFFFFF'),
        'warning on light surface': ('#825100', '#F8F9FF'),
        'warning on dark surface':  ('#FFB95F', '#0E141B'),
        'error on dark surface':    ('#FFB4AB', '#141218'),
    }
BRAND = ['#583AE2', '#684CF2', '#26008C']

# Every pair the screens draw, in the four schemes (#228): the filter may not take any of
# them below its WCAG minimum (or below its unfiltered value, if that is already lower).
AUDIT = {}
for _pair in json.loads((pathlib.Path(__file__).parent / 'contrast_pairs.json').read_text()):
    AUDIT.setdefault((_pair['fg'], _pair['bg']), (f"{_pair['scheme']}: {_pair['name']}", _pair['min']))

def evaluate(filt):
    des = {k: de2000(lab(seen(hexrgb(x), filt)), lab(seen(hexrgb(y), filt))) for k, (x, y) in PAIRS.items()}
    crs = {}
    for k, (fg, bg) in TEXT.items():
        f = np.clip(filt @ hexrgb(fg), 0, 1) if filt is not None else hexrgb(fg)
        b = np.clip(filt @ hexrgb(bg), 0, 1) if filt is not None else hexrgb(bg)
        crs[k] = contrast(f, b)
    # How far the brand colours drift for the viewer (lower is better, keeps the look).
    drift = max(de2000(lab(seen(hexrgb(c), None)), lab(seen(hexrgb(c), filt))) for c in BRAND) if filt is not None else 0
    return des, crs, drift

def report(name, filt):
    des, crs, drift = evaluate(filt)
    print(f'\n== {name}')
    for k, v in des.items(): print(f'  dE2000 {k:26} {v:6.1f}')
    for k, v in crs.items(): print(f'  contrast {k:24} {v:5.2f}{"  <AA" if v < 4.5 else ""}')
    print(f'  brand drift dE {drift:.1f}')
    return des, crs, drift




MAX_COEF = 1.25
MAX_CHECKER_DRIFT = 8.0
MAX_BRAND_DRIFT = 8.0
# Fixed seeds: the confusion pairs and the search are reproducible.
conf_rng = np.random.default_rng(SEEDS[DEFICIENCY])

CHECKER = ['#735244', '#C29682', '#627A9D', '#576C43', '#8580B1', '#67BDAA', '#D67E2C', '#505BA6',
           '#C15A63', '#5E3C6C', '#9DBC40', '#E0A32E', '#383D96', '#469449', '#AF363C', '#E7C71F',
           '#BB5695', '#0885A1', '#F3F3F2', '#C8C8C8', '#A0A0A0', '#7A7A79', '#555555', '#343434']

def confusion_pairs(n=60):
    # Direction the viewer cannot see: the null space of SIM in linear RGB.
    _, _, vt = np.linalg.svd(SIM); null = vt[-1]
    pairs = []
    while len(pairs) < n:
        c = conf_rng.uniform(0.1, 0.9, 3)
        t = conf_rng.uniform(0.15, 0.35)
        a, b = c + t * null, c - t * null
        if a.min() < 0 or b.min() < 0 or a.max() > 1 or b.max() > 1: continue
        pairs.append((unlin(a), unlin(b)))
    return pairs

CONF = confusion_pairs()

def de_seen(x, y, m):
    return de2000(lab(seen(x, m)), lab(seen(y, m)))

def metrics(m):
    app = {k: de_seen(hexrgb(x), hexrgb(y), m) for k, (x, y) in PAIRS.items()}
    status = {k: de_seen(hexrgb(x), hexrgb(y), m) for k, (x, y) in STATUS_PAIRS.items()}
    guard = {k: de_seen(hexrgb(x), hexrgb(y), m) for k, (x, y) in GUARD_PAIRS.items()}
    conf = np.array([de_seen(x, y, m) for x, y in CONF])
    def filt(c): return np.clip(m @ c, 0, 1) if m is not None else c
    crs = {k: contrast(filt(hexrgb(f)), filt(hexrgb(b))) for k, (f, b) in TEXT.items()}
    crs.update({AUDIT[(f, b)][0]: contrast(filt(hexrgb(f)), filt(hexrgb(b))) for f, b in AUDIT})
    checker = np.mean([de2000(lab(seen(hexrgb(c), None)), lab(seen(hexrgb(c), m))) for c in CHECKER]) if m is not None else 0
    brand = max(de2000(lab(seen(hexrgb(c), None)), lab(seen(hexrgb(c), m))) for c in BRAND) if m is not None else 0
    return app, status, guard, conf, crs, checker, brand

BASE_APP, BASE_STATUS, BASE_GUARD, BASE_CONF, BASE_CRS, _, _ = metrics(None)
MINIMUM = {name: minimum for name, minimum in AUDIT.values()}

def matrix(p):
    m = np.zeros((3, 3)); off = [(0, 1), (0, 2), (1, 0), (1, 2), (2, 0), (2, 1)]
    for v, (r, c) in zip(p, off): m[r, c] = v
    for r in range(3): m[r, r] = 1 - m[r].sum()
    return m

def score(p):
    m = matrix(p)
    app, status, guard, conf, crs, checker, brand = metrics(m)
    pen = sum(max(0, min(MINIMUM.get(k, 4.5), BASE_CRS[k]) - crs[k]) * 100 for k in crs)
    pen += sum(max(0, BASE_APP[k] - app[k]) * 10 for k in app)
    pen += sum(max(0, BASE_GUARD[k] - guard[k]) * 10 for k in guard)
    pen += max(0, checker - MAX_CHECKER_DRIFT) * 10 + max(0, brand - MAX_BRAND_DRIFT) * 10
    pen += max(0, np.abs(m).max() - MAX_COEF) * 100
    if DEFICIENCY == 'deuteranopia':
        pen += max(0, WARNING_ERROR_DARK_FLOOR - status['warning/error dark']) * 10
        for colour in STATUS_COLOURS:
            c = hexrgb(colour)
            apart = de2000(lab(np.clip(m @ c, 0, 1)), lab(np.clip(PROTANOPIA_TUNED @ c, 0, 1)))
            pen += max(0, MIN_DIFFERENCE_FROM_PROTANOPIA - apart) * 10
    return min([*app.values(), *status.values()]) + np.percentile(conf, 10) - pen

def show(name, m):
    app, status, guard, conf, crs, checker, brand = metrics(m)
    print(f'\n== {name}')
    if m is not None: print(np.array2string(m, precision=4, suppress_small=True))
    for k in PAIRS: print(f'  dE {k:26} {app[k]:5.1f}')
    for k in STATUS_PAIRS: print(f'  dE {k:26} {status[k]:5.1f}')
    for k in GUARD_PAIRS: print(f'  dE {k:26} {guard[k]:5.1f}  (kept >= {BASE_GUARD[k]:.1f})')
    print(f'  confusion pairs dE: p10 {np.percentile(conf, 10):.1f}  median {np.median(conf):.1f}')
    for k in TEXT: print(f'  AA {k:24} {crs[k]:5.2f}{"  <AA" if crs[k] < 4.5 else ""}')
    failing = [(k, v) for k, v in crs.items() if k in MINIMUM and v < min(MINIMUM[k], BASE_CRS[k]) - 1e-4]
    print(f'  audit (#228): {len(MINIMUM) - len(failing)}/{len(MINIMUM)} pairs keep their WCAG minimum')
    for k, v in failing: print(f'    below: {k} {v:.2f} (needs {MINIMUM[k]})')
    print(f'  ColorChecker drift {checker:.1f}   brand drift {brand:.1f}   max|coef| {np.abs(m).max() if m is not None else 1:.2f}')

if __name__ == '__main__':
    show('no filter', None)
    if DEFICIENCY == 'tritanopia':
        show('#219 blue/yellow daltonise', daltonise_blue_yellow())
    else:
        show('#219 daltonise 0.7/0.7', daltonise(0.7, 0.7))
    rng = np.random.default_rng(7)
    best_p, best_s = np.zeros(6), score(np.zeros(6))
    for restart in range(10):
        p = best_p + rng.normal(0, 0.3, 6) if restart else np.zeros(6)
        s, step = score(p), 0.2
        for it in range(1200):
            q = p + rng.normal(0, step, 6); t = score(q)
            if t > s: p, s = q, t
            if it % 300 == 299: step *= 0.6
        if s > best_s: best_p, best_s = p, s
        print(f'restart {restart}: {s:.2f} (best {best_s:.2f})', flush=True)
    m = matrix(best_p)
    show('tuned', m)
    # Round to 4 decimals, then fix the diagonal so each row still sums to exactly 1.
    m = m.round(4)
    for r in range(3): m[r, r] = round(1 - (m[r].sum() - m[r, r]), 4)
    print(f'\nKotlin ({DEFICIENCY.upper()}_CORRECTION):')
    print(',\n'.join(', '.join(f'{v:.4f}f' for v in row) for row in m.round(4)))
