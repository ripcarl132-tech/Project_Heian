#!/usr/bin/env python3
"""Convierte un modelo de criatura de Blockbench (Free Model) para que el mod lo dibuje con animación.

Uso:   python tools/convertir_entidad.py RUTA/modelo.bbmodel NOMBRE [--girar] [--vista vista.png]
--girar: usa esto si el frente del modelo mira hacia +Z (el script lo da vuelta y lo centra).
Ejemplo: python tools/convertir_entidad.py Lobo_Demonio.bbmodel shikigami_dog_white
Genera: src/main/resources/assets/jjkmod/entity_models/NOMBRE.json
        src/main/resources/assets/jjkmod/textures/entity/NOMBRE.png  (todas las texturas del modelo en una tira)

El modelo debe estar dividido en grupos con estos nombres para animarse:
  head, neck, tail, leg_front_left, leg_front_right, leg_back_left, leg_back_right, body
El punto de giro (pivot) de cada grupo es el origen que tenga en Blockbench.
El frente del modelo debe mirar hacia -Z (norte), como en Minecraft.
"""
import base64, io, json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw
from convertir_kamutoke import rot, caras_cubo, SALIDA


def normal(pts, centro):
    (ax, ay, az), (bx, by, bz), (cx, cy, cz) = pts[0], pts[1], pts[2]
    u = (bx - ax, by - ay, bz - az); v = (cx - ax, cy - ay, cz - az)
    n = (u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0])
    l = math.sqrt(sum(c * c for c in n)) or 1
    n = tuple(c / l for c in n)
    mid = [sum(p[i] for p in pts) / len(pts) for i in range(3)]
    if sum(n[i] * (mid[i] - centro[i]) for i in range(3)) < 0:
        n = tuple(-c for c in n)  # que apunte hacia afuera
    return n


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    modelo = json.load(open(sys.argv[1], encoding='utf-8')); nombre = sys.argv[2]
    texturas = [Image.open(io.BytesIO(base64.b64decode(t['source'].split(',', 1)[1]))).convert('RGBA') for t in modelo['textures']]
    ancho, alto = texturas[0].size
    uvw = modelo.get('resolution', {}).get('width', ancho); uvh = modelo.get('resolution', {}).get('height', alto)
    tira = Image.new('RGBA', (ancho * len(texturas), alto), (0, 0, 0, 0))
    for i, t in enumerate(texturas):
        tira.paste(t.resize((ancho, alto)), (i * ancho, 0))
    os.makedirs(os.path.join(SALIDA, 'textures/entity'), exist_ok=True)
    os.makedirs(os.path.join(SALIDA, 'entity_models'), exist_ok=True)
    tira.save(os.path.join(SALIDA, 'textures/entity', nombre + '.png'))
    por_id = {e['uuid']: e for e in modelo['elements']}
    info = {g['uuid']: g for g in modelo['groups']}
    grupos = []; todos = []
    def hijos(nodo):  # cubos del grupo, incluidos los de subgrupos
        for c in nodo['children']:
            if isinstance(c, dict):
                yield from hijos(c)
            else:
                yield c
    nodos = [n for n in modelo['outliner'] if isinstance(n, dict)]
    sueltos = [n for n in modelo['outliner'] if isinstance(n, str)]
    if sueltos:  # cubos sin grupo: se tratan como un grupo 'body'
        nodos.append({'uuid': '_sueltos', 'children': sueltos})
        info['_sueltos'] = {'name': 'body', 'origin': [0, 0, 0]}
    for nodo in nodos:
        g = info[nodo['uuid']]; quads = []
        for hijo in hijos(nodo):
            e = por_id.get(hijo) if isinstance(hijo, str) else None
            if not e or e['type'] != 'cube' or e.get('export') is False:
                continue
            origen = e.get('origin', [0, 0, 0]); euler = e.get('rotation', [0, 0, 0])
            centro = rot([(e['from'][i] + e['to'][i]) / 2 for i in range(3)], euler, origen)
            for nombre_cara, cara in zip(e['faces'], caras_cubo(e)):
                pass
            for cara in caras_cubo(e):
                pts = [rot(p, euler, origen) for p, _ in cara]
                n = normal(pts, centro)
                fila = []
                for (p, (u, v)), q in zip(cara, pts):
                    fila += [q[0] / 16, q[1] / 16, q[2] / 16, u, v]
                quads.append((fila, n, e))
        grupos.append((g, quads))
    # índice de textura por cara
    salida = []
    for g, quads in grupos:
        lista = []
        for fila, n, e in quads:
            idx = 0
            for cara in e['faces'].values():
                if cara.get('texture') is not None and cara.get('uv'):
                    u1, v1, u2, v2 = cara['uv']
                    if any(abs(fila[3] - x) < 1e-6 for x in (u1, u2)) and any(abs(fila[4] - y) < 1e-6 for y in (v1, v2)):
                        idx = cara['texture']; break
            for k in range(4):
                fila[k * 5 + 3] = round((idx * ancho + fila[k * 5 + 3] / uvw * ancho) / (ancho * len(texturas)), 5)
                fila[k * 5 + 4] = round(fila[k * 5 + 4] / uvh, 5)
                for c in range(3):
                    fila[k * 5 + c] = round(fila[k * 5 + c], 5)
            lista.append(fila + [round(c, 4) for c in n])
        o = g.get('origin', [0, 0, 0])
        salida.append({'name': g['name'], 'pivot': [o[0] / 16, o[1] / 16, o[2] / 16], 'quads': lista})
        todos += lista
    if '--girar' in sys.argv:  # frente hacia +Z -> -Z, y centrado en X y Z
        pts = [(q[k * 5], q[k * 5 + 2]) for g in salida for q in g['quads'] for k in range(4)]
        cx = (min(p[0] for p in pts) + max(p[0] for p in pts)) / 2; cz = (min(p[1] for p in pts) + max(p[1] for p in pts)) / 2
        for g in salida:
            g['pivot'] = [-(g['pivot'][0] - cx), g['pivot'][1], -(g['pivot'][2] - cz)]
            for q in g['quads']:
                for k in range(4):
                    q[k * 5] = round(-(q[k * 5] - cx), 5); q[k * 5 + 2] = round(-(q[k * 5 + 2] - cz), 5)
                q[20] = -q[20]; q[22] = -q[22]
        todos = [q for g in salida for q in g['quads']]
    json.dump({'groups': salida}, open(os.path.join(SALIDA, 'entity_models', nombre + '.json'), 'w'), separators=(',', ':'))
    print(sum(len(g['quads']) for g in salida), 'caras en', len(salida), 'grupos')
    if '--vista' in sys.argv:  # vista lateral: el frente (-Z) queda a la izquierda
        lienzo = Image.new('RGB', (800, 560), (16, 16, 22)); d = ImageDraw.Draw(lienzo); px = tira.load()
        for q in sorted(todos, key=lambda q: -(q[0] + q[5] + q[10] + q[15])):
            if q[20] < -0.01:
                continue
            pts = [(400 + q[k * 5 + 2] * 16 * 8, 500 - q[k * 5 + 1] * 16 * 8) for k in range(4)]
            u = sum(q[k * 5 + 3] for k in range(4)) / 4 * tira.width; v = sum(q[k * 5 + 4] for k in range(4)) / 4 * tira.height
            c = px[min(tira.width - 1, int(u)), min(tira.height - 1, int(v))]
            d.polygon(pts, fill=c[:3] if c[3] else (60, 60, 60))
        lienzo.save(sys.argv[sys.argv.index('--vista') + 1])


if __name__ == '__main__':
    main()
