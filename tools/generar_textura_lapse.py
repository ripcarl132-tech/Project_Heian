#!/usr/bin/env python3
"""Genera la textura de la esfera de Lapse blue: textures/entity/lapse_blue.png (256x256).

Es un atlas de 4 celdas de 128x128:  arriba-izquierda = NÚCLEO, arriba-derecha = HALO,
abajo-izquierda = REMOLINO, abajo-derecha = ARCOS.  El render (LapseBlueRenderer) las apila.
Uso:   python tools/generar_textura_lapse.py [--vista vista.png]
Requiere: Python 3, Pillow y numpy (pip install pillow numpy).
Ajustes: colores de las rampas y el número de brazos del remolino (BRAZOS) al inicio.
"""
import os, sys
import numpy as np
from PIL import Image

C = 128
BRAZOS = 4
SALIDA = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                      '..', 'src/main/resources/assets/jjkmod/textures/entity/lapse_blue.png')

yy, xx = np.mgrid[0:C, 0:C].astype(np.float32)
dx = (xx - (C - 1) / 2) / (C / 2)
dy = (yy - (C - 1) / 2) / (C / 2)
r = np.sqrt(dx * dx + dy * dy)
th = np.arctan2(dy, dx)
rng = np.random.default_rng(7)


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def mezcla(c1, c2, t):
    t = t[..., None]
    return np.array(c1, np.float32) * (1 - t) + np.array(c2, np.float32) * t


def envolver(a):
    return (a + np.pi) % (2 * np.pi) - np.pi


def celda(rgb, alpha):
    out = np.zeros((C, C, 4), np.float32)
    out[..., :3] = rgb
    out[..., 3] = np.clip(alpha, 0, 1) * 255
    return out


# ---------- NÚCLEO: esfera blanca-celeste con borde irregular y fragmentos oscuros ----------
borde = 0.80 + 0.03 * np.sin(3 * th + 1.3) + 0.02 * np.sin(7 * th + 0.4) + 0.015 * np.sin(13 * th + 2.1)
for _ in range(7):  # picos de energía en el borde
    ang = rng.uniform(-np.pi, np.pi)
    borde += rng.uniform(0.03, 0.09) * np.exp(-(envolver(th - ang) / rng.uniform(0.06, 0.12)) ** 2)
d = r / borde
rgb = mezcla((255, 255, 255), (185, 238, 255), smooth(0.35, 0.78, d))
rgb = mezcla(rgb, (70, 160, 255), smooth(0.74, 1.0, d))
# fragmentos azul oscuro dentro, como en la referencia
ruido = sum(np.sin(xx * f1 + yy * f2 + p) for f1, f2, p in
            [(0.21, 0.13, 1.0), (0.11, 0.26, 2.3), (0.33, 0.07, 4.1), (0.05, 0.31, 5.2)])
frag = smooth(1.75, 2.3, ruido) * smooth(0.25, 0.45, d) * (1 - smooth(0.65, 0.9, d))
rgb = rgb * (1 - 0.5 * frag[..., None]) + np.array((25, 90, 220), np.float32) * 0.5 * frag[..., None]
nucleo = celda(rgb, 1 - smooth(0.86, 1.0, d))

# ---------- HALO: resplandor azul suave ----------
alpha = (0.75 * np.exp(-(r / 0.42) ** 2) + 0.25 * np.exp(-(r / 0.75) ** 2)) * (1 - smooth(0.7, 1.0, r))
halo = celda(mezcla((110, 190, 255), (60, 140, 255), smooth(0.0, 0.8, r)), alpha)

# ---------- REMOLINO: brazos en espiral que se desvanecen hacia fuera ----------
s = th - 4.2 * r
brazo = (0.5 + 0.5 * np.cos(BRAZOS * s)) ** 3
fino = 0.88 + 0.12 * np.cos(11 * th + 5 * r)
env = smooth(0.07, 0.2, r) * (1 - smooth(0.45, 1.0, r)) ** 1.1
remolino = celda(mezcla((255, 255, 255), (120, 205, 255), smooth(0.1, 0.8, r)), brazo * fino * env * 0.95)

# ---------- ARCOS: anillo fino de luz, solo en tramos que se apagan por los extremos ----------
anillo = np.exp(-((r - 0.80) / 0.017) ** 2)
brillo = np.exp(-((r - 0.80) / 0.06) ** 2) * 0.35
tramo = np.exp(-(np.abs(envolver(th - 0.7)) / 1.0) ** 4) + 0.8 * np.exp(-(np.abs(envolver(th - 0.7 - np.pi)) / 0.5) ** 4)
arcos = celda(mezcla((255, 255, 255), (150, 215, 255), smooth(0.0, 1.0, np.abs(envolver(th - 0.7)) / 1.5)),
              (anillo + brillo) * np.clip(tramo, 0, 1))

atlas = np.zeros((2 * C, 2 * C, 4), np.float32)
atlas[0:C, 0:C] = nucleo
atlas[0:C, C:2 * C] = halo
atlas[C:2 * C, 0:C] = remolino
atlas[C:2 * C, C:2 * C] = arcos
img = Image.fromarray(atlas.astype(np.uint8), 'RGBA')
os.makedirs(os.path.dirname(SALIDA), exist_ok=True)
img.save(SALIDA)
print('textura escrita en', os.path.normpath(SALIDA))

if '--vista' in sys.argv:  # imagen de comprobación aproximada de cómo se apilan las capas
    from PIL import ImageOps
    N = 640
    fondo = Image.new('RGBA', (N, N), (12, 18, 32, 255))
    ppu = 78  # píxeles por bloque

    def capa(celda_xy, mitad, giro=0, aplastar=1.0, alfa=1.0):
        t = img.crop((celda_xy[0] * C, celda_xy[1] * C, celda_xy[0] * C + C, celda_xy[1] * C + C))
        lado = int(2 * mitad * ppu)
        t = t.resize((lado, lado), Image.LANCZOS)
        if giro:
            t = t.rotate(giro, resample=Image.BICUBIC)
        if aplastar != 1.0:
            t = t.resize((t.width, max(2, int(t.height * aplastar))), Image.LANCZOS)
        if alfa < 1:
            t.putalpha(t.getchannel('A').point(lambda v: int(v * alfa)))
        fondo.alpha_composite(t, (N // 2 - t.width // 2, N // 2 - t.height // 2))

    capa((1, 0), 3.2, alfa=0.55)
    capa((0, 1), 2.2, giro=20)
    capa((0, 1), 1.7, giro=-35, alfa=0.6)
    capa((1, 1), 2.4, giro=15, aplastar=0.45)
    capa((1, 1), 2.9, giro=-70, aplastar=0.6)
    capa((1, 1), 2.1, giro=100, aplastar=0.8)
    capa((0, 0), 1.45)
    fondo.convert('RGB').save(sys.argv[sys.argv.index('--vista') + 1])
