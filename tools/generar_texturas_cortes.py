#!/usr/bin/env python3
"""Genera las texturas de los cortes: una línea negra fina con borde blanco y un resplandor suave.

Uso:   python tools/generar_texturas_cortes.py
Genera en src/main/resources/assets/jjkmod/textures/entity/ (128x128, 6 cuadros de animación cada una):
  slash_0..5.png       corte de Desmantelar (línea larga que crece y se afina hasta desaparecer)
  cleave_cut_0..5.png  cortes cortos del torbellino de Cleave
Requiere: Python 3 y Pillow (pip install pillow).
Ajustes: GLOW (fuerza del resplandor), BORDE_EXTRA (grosor del borde blanco) y las listas SLASH / CLEAVE.
"""
import math, os
from PIL import Image, ImageDraw, ImageFilter

GLOW = 1.0          # fuerza del resplandor blanco (0 = sin resplandor)
BORDE_EXTRA = 0.0   # suma píxeles al borde blanco
SALIDA = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                      '..', 'src/main/resources/assets/jjkmod/textures/entity')
S = 4               # sobremuestreo para que los bordes salgan suaves
N = 128 * S


def linea(frac_len, w0, borde, glow_alpha, alpha_total, ang_deg=-45, max_half=52, quiebres=True):
    """Medidas en píxeles de una textura de 128."""
    borde += BORDE_EXTRA
    ang = math.radians(ang_deg)
    ux, uy = math.cos(ang), math.sin(ang)
    nx, ny = -uy, ux
    c = N / 2
    half = max_half * frac_len * S

    def poligono(ancho):
        izq, der = [], []
        for i in range(61):
            t = -1 + 2 * i / 60
            w = max(0.25 * S, (ancho * S) * (1 - abs(t) ** 1.7))
            px, py = c + ux * t * half, c + uy * t * half
            izq.append((px + nx * w, py + ny * w))
            der.append((px - nx * w, py - ny * w))
        return izq + der[::-1]

    g = Image.new("L", (N, N), 0)
    ImageDraw.Draw(g).polygon(poligono(w0 + borde + 1.0), fill=255)
    g = g.filter(ImageFilter.GaussianBlur(3.6 * S)).point(lambda v: min(255, int(v * 1.15 * glow_alpha * GLOW)))
    capa_glow = Image.new("RGBA", (N, N), (255, 255, 255, 0)); capa_glow.putalpha(g)

    b = Image.new("L", (N, N), 0)
    ImageDraw.Draw(b).polygon(poligono(w0 + borde), fill=255)
    capa_borde = Image.new("RGBA", (N, N), (255, 255, 255, 0)); capa_borde.putalpha(b)

    k = Image.new("L", (N, N), 0)
    d = ImageDraw.Draw(k)
    d.polygon(poligono(w0), fill=255)
    if quiebres and frac_len > 0.6:   # pequeños cortes en la línea, cerca de los extremos
        for t in (-0.78, -0.62, 0.66, 0.82):
            px, py = c + ux * t * half, c + uy * t * half
            d.ellipse([px - 1.1 * S, py - 1.1 * S, px + 1.1 * S, py + 1.1 * S], fill=0)
    capa_nucleo = Image.new("RGBA", (N, N), (0, 0, 0, 0)); capa_nucleo.putalpha(k)

    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    for capa in (capa_glow, capa_borde, capa_nucleo):
        img.alpha_composite(capa)
    if alpha_total < 1:
        img.putalpha(img.getchannel("A").point(lambda v: int(v * alpha_total)))
    return img.resize((128, 128), Image.LANCZOS)


# Desmantelar: la línea crece, llega a su máximo y se afina hasta desaparecer.
SLASH = [
    dict(frac_len=0.30, w0=0.8, borde=1.7, glow_alpha=0.5, alpha_total=1.0),
    dict(frac_len=0.70, w0=1.5, borde=2.1, glow_alpha=0.8, alpha_total=1.0),
    dict(frac_len=1.00, w0=2.0, borde=2.3, glow_alpha=1.0, alpha_total=1.0),
    dict(frac_len=1.00, w0=1.7, borde=2.1, glow_alpha=0.9, alpha_total=1.0),
    dict(frac_len=1.00, w0=1.0, borde=1.7, glow_alpha=0.6, alpha_total=0.75),
    dict(frac_len=1.00, w0=0.5, borde=1.3, glow_alpha=0.3, alpha_total=0.40),
]
# Cleave: líneas más cortas y delgadas (se ven varias a la vez alrededor de la víctima).
CLEAVE = [
    dict(frac_len=0.25, w0=0.6, borde=1.5, glow_alpha=0.5, alpha_total=1.0, max_half=42, quiebres=False),
    dict(frac_len=0.60, w0=1.1, borde=1.8, glow_alpha=0.8, alpha_total=1.0, max_half=42, quiebres=False),
    dict(frac_len=0.85, w0=1.5, borde=2.0, glow_alpha=1.0, alpha_total=1.0, max_half=42, quiebres=False),
    dict(frac_len=0.85, w0=1.2, borde=1.8, glow_alpha=0.9, alpha_total=1.0, max_half=42, quiebres=False),
    dict(frac_len=0.85, w0=0.7, borde=1.4, glow_alpha=0.5, alpha_total=0.70, max_half=42, quiebres=False),
    dict(frac_len=0.85, w0=0.4, borde=1.1, glow_alpha=0.25, alpha_total=0.35, max_half=42, quiebres=False),
]

if __name__ == "__main__":
    os.makedirs(SALIDA, exist_ok=True)
    for i, kw in enumerate(SLASH):
        linea(**kw).save(os.path.join(SALIDA, 'slash_%d.png' % i))
    for i, kw in enumerate(CLEAVE):
        linea(**kw).save(os.path.join(SALIDA, 'cleave_cut_%d.png' % i))
    print('texturas escritas en', os.path.normpath(SALIDA))
