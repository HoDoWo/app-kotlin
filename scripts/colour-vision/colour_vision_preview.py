"""Ishihara-style plate and app screenshot check for the red/green filters (#220, #221).

Writes PNGs: original | viewer without filter | viewer with filter.
Usage: python3 colour_vision_preview.py protanopia|deuteranopia OUT_DIR [NO_FILTER.png FILTERED.png]
The screenshots are `adb exec-out screencap -p` of the same screen with Colour
filter Off and the chosen filter; FILTERS must match ColourVisionMatrix.*_CORRECTION.
"""
import sys, zlib, struct
import numpy as np

# Machado 2009 simulation and the tuned correction, per deficiency.
SIMS = {
    'protanopia': np.array([[0.152286, 1.052583, -0.204868],
                            [0.114503, 0.786281, 0.099216],
                            [-0.003882, -0.048116, 1.051998]]),
    'deuteranopia': np.array([[0.367322, 0.860646, -0.227968],
                              [0.280085, 0.672501, 0.047413],
                              [-0.011820, 0.042940, 0.968881]]),
}
FILTERS = {
    'protanopia': np.array([[0.6612, -0.1778, 0.5166],
                            [0.1328, 0.9169, -0.0497],
                            [-0.7423, 0.8871, 0.8552]]),
    'deuteranopia': np.array([[0.8967, 0.0074, 0.0959],
                              [0.4764, 0.3733, 0.1503],
                              [-0.2283, 0.3440, 0.8843]]),
}
if len(sys.argv) < 3 or sys.argv[1] not in SIMS:
    sys.exit(__doc__)
DEFICIENCY = sys.argv[1]
SIM, FILTER = SIMS[DEFICIENCY], FILTERS[DEFICIENCY]

def lin(c): return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
def unlin(c): c = np.clip(c, 0, 1); return np.where(c <= 0.0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - 0.055)
def apply(img, m): return np.clip(img @ m.T, 0, 1)
def seen(img): return unlin(lin(img) @ SIM.T)

def write_png(path, img):
    a = (np.clip(img, 0, 1) * 255).round().astype(np.uint8)
    h, w, _ = a.shape
    raw = b''.join(b'\x00' + a[y].tobytes() for y in range(h))
    def chunk(t, d): return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 2, 0, 0, 0))
    png += chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')
    open(path, 'wb').write(png)

def read_png(path):
    data = open(path, 'rb').read(); pos = 8; idat = b''; w = h = 0; ct = 0
    while pos < len(data):
        n = struct.unpack('>I', data[pos:pos+4])[0]; t = data[pos+4:pos+8]; d = data[pos+8:pos+8+n]; pos += 12 + n
        if t == b'IHDR': w, h, bd, ct = struct.unpack('>IIBB', d[:10])
        elif t == b'IDAT': idat += d
    ch = {2: 3, 6: 4}[ct]; raw = zlib.decompress(idat); stride = w * ch
    out = np.zeros((h, stride), np.int32); prev = np.zeros(stride, np.int32); i = 0
    for y in range(h):
        f = raw[i]; line = np.frombuffer(raw[i+1:i+1+stride], np.uint8).astype(np.int32); i += 1 + stride
        cur = np.zeros(stride, np.int32)
        if f == 0: cur = line
        elif f == 2: cur = (line + prev) & 255
        else:
            for x in range(stride):
                a = cur[x-ch] if x >= ch else 0; b = prev[x]; c = prev[x-ch] if x >= ch else 0
                if f == 1: p = a
                elif f == 3: p = (a + b) // 2
                else:
                    pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                    p = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
                cur[x] = (line[x] + p) & 255
        out[y] = cur; prev = cur
    return (out.reshape(h, w, ch)[:, :, :3] / 255.0)

def plate(size=360, seed=220):
    """Dots in confusable red/orange vs green/olive; a '7' drawn in the red family."""
    rng = np.random.default_rng(seed)
    img = np.ones((size, size, 3))
    yy, xx = np.mgrid[0:size, 0:size]
    digit = np.zeros((size, size), bool)
    s = size / 360
    digit |= (yy > 90*s) & (yy < 130*s) & (xx > 110*s) & (xx < 250*s)
    for t in np.linspace(0, 1, 200):
        cx, cy = (250 - 90*t) * s, (130 + 150*t) * s
        digit |= (xx - cx)**2 + (yy - cy)**2 < (20*s)**2
    reds = np.array([[0.85, 0.35, 0.25], [0.90, 0.45, 0.30], [0.80, 0.40, 0.20], [0.88, 0.50, 0.35]])
    greens = np.array([[0.55, 0.60, 0.25], [0.60, 0.65, 0.30], [0.50, 0.58, 0.28], [0.62, 0.62, 0.35]])
    for _ in range(1400):
        r = rng.uniform(5, 11) * s
        cx, cy = rng.uniform(0, size, 2)
        if (cx - size/2)**2 + (cy - size/2)**2 > (size/2 - 8)**2: continue
        inside = digit[int(min(cy, size-1)), int(min(cx, size-1))]
        col = (reds if inside else greens)[rng.integers(4)] * rng.uniform(0.9, 1.05)
        mask = (xx - cx)**2 + (yy - cy)**2 < r**2
        img[mask] = np.clip(col, 0, 1)
    return img

def triptych(img):
    gap = np.ones((img.shape[0], 12, 3))
    return np.concatenate([img, gap, seen(img), gap, seen(apply(img, FILTER))], axis=1)

if __name__ == '__main__':
    out = sys.argv[2]
    write_png(f'{out}/{DEFICIENCY}_plate.png', triptych(plate()))
    if len(sys.argv) > 4:
        orig, filt = read_png(sys.argv[3]), read_png(sys.argv[4])
        gap = np.ones((orig.shape[0], 24, 3))
        # Real pipeline: the filtered screenshot comes from the phone (GPU), then simulated.
        write_png(f'{out}/{DEFICIENCY}_screen.png', np.concatenate([orig, gap, seen(orig), gap, seen(filt)], axis=1)[::2, ::2])
