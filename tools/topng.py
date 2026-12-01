import sys, zlib, struct, glob

def read_pnm(path):
    data = open(path, 'rb').read()
    toks, i = [], 0
    while len(toks) < 4:
        while data[i:i+1].isspace(): i += 1
        if data[i:i+1] == b'#':
            while data[i:i+1] not in (b'\n', b''): i += 1
            continue
        j = i
        while not data[j:j+1].isspace(): j += 1
        toks.append(data[i:j]); i = j
    magic, w, h, mx = toks[0].decode(), int(toks[1]), int(toks[2]), int(toks[3])
    ch = 3 if magic in ('P3', 'P6') else 1
    if magic in ('P5', 'P6'):
        px = list(data[i+1:i+1+w*h*ch])
    else:
        px = [int(t) for t in data[i:].split()[:w*h*ch]]
    if mx != 255: px = [v*255//mx for v in px]
    return w, h, ch, bytes(px)

def write_png(path, w, h, ch, px):
    raw = b''.join(b'\x00' + px[y*w*ch:(y+1)*w*ch] for y in range(h))
    def chunk(t, d):
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)
    ihdr = struct.pack('>IIBBBBB', w, h, 8, 2 if ch == 3 else 0, 0, 0, 0)
    open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr) + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))

for f in (sys.argv[1:] or glob.glob('*.pgm') + glob.glob('*.ppm')):
    write_png(f.rsplit('.', 1)[0] + '.png', *read_pnm(f))
    print('converted', f)
