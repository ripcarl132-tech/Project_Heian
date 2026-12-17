#!/usr/bin/env python3
"""Convierte un modelo de Blockbench (.bbmodel, formato Free Model) en la malla que dibuja el mod.

Uso:   python tools/convertir_kamutoke.py RUTA/AL/modelo.bbmodel [--nombre kamutoke] [--escala 0.5] [--vista vista.png]
(--nombre es el id del objeto: kamutoke, katana_roja, etc.)
Genera: src/main/resources/assets/jjkmod/NOMBRE_mesh.json   (caras del modelo)
        src/main/resources/assets/jjkmod/textures/item/NOMBRE.png (textura)
Requiere: Python 3 y Pillow (pip install pillow).

Soporta cubos con cualquier rotación y mallas (mesh). Las medidas se ajustan con las
constantes de abajo; no hace falta tocar nada más.
"""
import base64, io, json, math, os, sys
from PIL import Image, ImageDraw

ESCALA = 0.5          # tamaño en la mano (sube el número para una espada más grande)
SEPARACION_AGARRE = 7 # unidades entre el agarre y el centro del objeto en la pantalla
ROTACION_Z = -45      # inclinación: la punta apunta arriba a la derecha, como una espada normal
RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SALIDA = os.path.join(RAIZ, 'src/main/resources/assets/jjkmod')


def rot(v, euler, origen):
    """Rotación libre de Blockbench: orden Z·Y·X alrededor del origen del elemento."""
    x, y, z = (v[i] - origen[i] for i in range(3))
    rx, ry, rz = (math.radians(a) for a in euler)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return [x + origen[0], y + origen[1], z + origen[2]]


def caras_cubo(e):
    (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
    esquinas = {
        'north': [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)],
        'south': [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
        'east':  [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)],
        'west':  [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
        'up':    [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
        'down':  [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]}
    for nombre, pts in esquinas.items():
        cara = e['faces'].get(nombre)
        if not cara or cara.get('texture') is None or not cara.get('uv'):
            continue
        u1, v1, u2, v2 = cara['uv']
        uvs = [(u1, v1), (u1, v2), (u2, v2), (u2, v1)]
        yield [(p, uv) for p, uv in zip(pts, uvs)]


def caras_malla(e):
    for cara in e['faces'].values():
        ids = cara['vertices']
        grupos = [ids] if len(ids) <= 4 else [[ids[0], ids[i], ids[i + 1]] for i in range(1, len(ids) - 1)]
        for g in grupos:
            g = list(g) + [g[-1]] * (4 - len(g))
            yield [(e['vertices'][i], cara['uv'][i]) for i in g]


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    def opcion(nombre, defecto):
        return sys.argv[sys.argv.index(nombre) + 1] if nombre in sys.argv else defecto
    global ESCALA
    ESCALA = float(opcion('--escala', ESCALA)); id_objeto = opcion('--nombre', 'kamutoke')
    modelo = json.load(open(sys.argv[1], encoding='utf-8'))
    tex = modelo['textures'][0]
    img = Image.open(io.BytesIO(base64.b64decode(tex['source'].split(',', 1)[1]))).convert('RGBA')
    ancho, alto = img.size
    if ancho != alto:
        lado = max(ancho, alto); lienzo = Image.new('RGBA', (lado, lado), (0, 0, 0, 0)); lienzo.paste(img, (0, 0)); img = lienzo
    lado = img.width
    os.makedirs(os.path.join(SALIDA, 'textures/item'), exist_ok=True)
    img.save(os.path.join(SALIDA, 'textures/item/' + id_objeto + '.png'))

    grupos = {g['uuid']: g['name'] for g in modelo.get('groups', [])}
    agarre = [e for e in modelo['elements'] if e['type'] == 'cube' and any(
        c == e['uuid'] for n in modelo['outliner'] if grupos.get(n['uuid']) in ('grip', 'handle', 'empunadura') for c in n['children'] if isinstance(c, str))]
    ys = [e['from'][1] for e in agarre] + [e['to'][1] for e in agarre]
    pivote_y = (min(ys) + max(ys)) / 2 + SEPARACION_AGARRE / ESCALA if ys else 0
    a = math.radians(ROTACION_Z); ca, sa = math.cos(a), math.sin(a)

    def final(p):
        x, y, z = p[0] * ESCALA, (p[1] - pivote_y) * ESCALA, p[2] * ESCALA
        return [(8 + x * ca - y * sa) / 16, (8 + x * sa + y * ca) / 16, (8 + z) / 16]

    quads = []
    for e in modelo['elements']:
        if e.get('export') is False or e.get('visibility') is False:
            continue
        if e['type'] == 'cube':
            origen = e.get('origin', [0, 0, 0]); euler = e.get('rotation', [0, 0, 0])
            for cara in caras_cubo(e):
                quads.append([(final(rot(p, euler, origen)), uv) for p, uv in cara])
        elif e['type'] == 'mesh':
            for cara in caras_malla(e):
                quads.append([(final(p), uv) for p, uv in cara])
    datos = [[round(c, 5) for p, uv in q for c in (*p, uv[0] / lado, uv[1] / lado)] for q in quads]
    json.dump(datos, open(os.path.join(SALIDA, id_objeto + '_mesh.json'), 'w'), separators=(',', ':'))
    print(len(datos), 'caras escritas')

    if '--vista' in sys.argv:  # imagen de comprobación (vista frontal)
        lienzo = Image.new('RGB', (640, 640), (16, 16, 22)); d = ImageDraw.Draw(lienzo); px = img.load()
        for q in sorted(quads, key=lambda q: sum(p[2] for p, _ in q)):
            pts = [(320 + (p[0] * 16 - 8) * 20, 320 - (p[1] * 16 - 8) * 20) for p, _ in q]
            u = sum(uv[0] for _, uv in q) / 4; v = sum(uv[1] for _, uv in q) / 4
            c = px[min(lado - 1, int(u)), min(lado - 1, int(v))]
            d.polygon(pts, fill=c[:3] if c[3] else (60, 60, 60))
        lienzo.save(sys.argv[sys.argv.index('--vista') + 1])


if __name__ == "__main__":
    main()
