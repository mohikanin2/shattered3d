#!/usr/bin/env python3
"""Builds the page for reviewing the graphics.
Pictures come from the game started with SPD_FP_ART=<folder>.
usage: make.py <pictures folder> <output folder> <repository root>"""
import json, os, re, shutil, sys

pictures, out, repo = sys.argv[1:4]
messages = os.path.join(repo, 'core/src/main/assets/messages')

def names(part):
    found = {}
    with open(os.path.join(messages, part, part + '_pl.properties'), encoding='utf-8') as f:
        for line in f:
            m = re.match(r'[\w.$]*?\.([\w$]+)\.name=(.*)', line.strip())
            if m:
                found.setdefault(m.group(1), m.group(2))
    return found

mobs, items = names('actors'), names('items')
things = {
    'chest_WOODEN': 'Skrzynia drewniana', 'chest_GOLDEN': 'Skrzynia zamknięta (złota)',
    'chest_CRYSTAL_CHEST': 'Skrzynia kryształowa', 'tomb': 'Grobowiec', 'skeleton': 'Szkielet',
    'remains': 'Szczątki bohatera', 'barrel': 'Beczka (kanały)', 'cage': 'Klatka (więzienie)',
    'ironbox': 'Żelazna skrzynia (jaskinie)', 'urn': 'Urna (miasto)', 'gravestone': 'Nagrobek (piekło)',
    'statue': 'Posąg', 'cauldron': 'Kocioł alchemiczny', 'barricade': 'Barykada', 'crystals': 'Kryształy',
    'mimic': 'Mimik', 'boulder': 'Głaz', 'pedestal': 'Cokół', 'well': 'Studnia'}

os.makedirs(os.path.join(out, 'img'), exist_ok=True)
sections = {'scene': ('Widok w grze', []), 'obj': ('Rzeczy 3D', []), 'mob': ('Moby', []), 'item': ('Itemy', [])}
for file in sorted(os.listdir(pictures)):
    if not file.endswith('.png') or file.endswith('~front.png'):
        continue
    ident = file[:-4]
    kind, name = ident.split('-', 1)
    key = name.split('$')[-1].lower()
    label = {'scene': 'Pokój, widok ' + name, 'obj': things.get(name, name),
             'mob': mobs.get(key, name), 'item': items.get(key, name)}[kind]
    safe = ident.replace('$', '_')
    shutil.copy(os.path.join(pictures, file), os.path.join(out, 'img', safe + '.png'))
    entry = {'id': safe, 'name': label[:1].upper() + label[1:]}
    front = os.path.join(pictures, ident + '~front.png')
    if os.path.exists(front):
        shutil.copy(front, os.path.join(out, 'img', safe + '~front.png'))
        entry['front'] = True
    sections[kind][1].append(entry)

with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'page.html'), encoding='utf-8') as f:
    page = f.read()
with open(os.path.join(out, 'index.html'), 'w', encoding='utf-8') as f:
    #every version of the game starts with no opinions
    with open(os.path.join(repo, 'core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/scenes/FirstPersonUpdate.java'),
              encoding='utf-8') as u:
        build = re.search(r'BUILD = (\d+)', u.read()).group(1)
    f.write(page.replace('/*BUILD*/', build).replace('/*DATA*/[]', json.dumps(list(sections.values()), ensure_ascii=False)))
print(sum(len(s[1]) for s in sections.values()), 'pictures')
