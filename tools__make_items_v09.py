#!/usr/bin/env python3
"""Builds app__src__main__assets__atlas.png (1024 x 2048) for BlockWorld 0.9.

Upper half (1024 x 1024): the world atlas (blocks, creatures). It is copied unchanged from the old atlas.
Lower half (1024 x 1024): the item atlas. Item N has its picture in tile N - 100 (16 x 16 tiles of 64 x 64 px).

Usage (all tools__*.py files in one folder):
    python3 tools__make_items_v09.py [old_atlas.png] [new_atlas.png] [preview_prefix]
Without arguments it reads the existing app__src__main__assets__atlas.png and writes the result to the same place.
If the old atlas is already 1024 x 2048 only its upper half is used.
"""
import os
import sys
import numpy as np
from PIL import Image

from tools__art_lib import S, to_image, sheet
from tools__art_weapons import fit, FAMILIES_5
import tools__art_weapons as W
import tools__art_ranged as R
import tools__art_armor as A
import tools__art_misc as M

FAM_ORDER = ['pickaxe', 'axe', 'shovel', 'sword', 'spear', 'hammer', 'battleaxe',
             'dagger', 'rapier', 'scimitar', 'mace', 'halberd', 'greatsword']
TOOL_BASE, SPEAR_BASE, HAMMER_BASE, BATTLE_BASE = 120, 160, 165, 170
HIGH_BASE, FAM_BASE, ARMOR_BASE, ARMOR2_BASE = 198, 212, 140, 254
LAST = 277
# armor sets in the order of SET_ORDER: leather, chain, bone, iron, gold, amber, frost, scale, diamond, emerald, obsidian
SET_BASE = [ARMOR_BASE, ARMOR2_BASE, ARMOR2_BASE + 4, ARMOR_BASE + 4, ARMOR_BASE + 8, ARMOR2_BASE + 8,
            ARMOR2_BASE + 12, ARMOR_BASE + 16, ARMOR_BASE + 12, ARMOR2_BASE + 20, ARMOR2_BASE + 16]


def melee_id(fam, tier):
    """Same numbering as Items.meleeId in Items.kt."""
    if fam >= 7:
        return FAM_BASE + (fam - 7) * 7 + tier
    if tier >= 5:
        return HIGH_BASE + fam * 2 + (tier - 5)
    if fam == 4:
        return SPEAR_BASE + tier
    if fam == 5:
        return HAMMER_BASE + tier
    if fam == 6:
        return BATTLE_BASE + tier
    return TOOL_BASE + tier * 4 + fam


def catalog():
    """id -> (label, function without arguments that returns a 64 x 64 RGBA array)."""
    cat = {}
    for fam, name in enumerate(FAM_ORDER):
        for tier in range(7):
            cat[melee_id(fam, tier)] = ('%s %s' % (name, W.TIERS[tier]), (lambda n=name, t=tier: fit(FAMILIES_5[n], t)))
    special = {
        115: W.tooth_sword, 116: W.claw_dagger, 187: W.bone_sword, 188: W.bone_club, 189: W.tooth_axe,
        190: W.claw_sickle, 191: W.amber_sword, 192: W.frost_blade, 193: W.trident, 186: W.shears,
        113: R.arrow, 114: R.bow, 175: R.crossbow, 176: R.shield_wood, 181: R.iron_arrow, 182: R.diamond_arrow,
        183: R.longbow, 184: R.bone_bow, 185: R.heavy_crossbow, 194: R.shield_iron, 195: R.shield_scale,
        196: R.shield_diamond, 197: R.shield_obsidian,
    }
    for i, fn in special.items():
        cat[i] = (fn.__name__, (lambda fn=fn: fit(fn)))
    for i, fn in M.MISC.items():
        cat[i] = (fn.__name__, (lambda fn=fn: fit(fn)))
    for s, name in enumerate(A.SET_ORDER):
        for p, fn in enumerate(A.PIECES):
            cat[SET_BASE[s] + p] = ('%s %s' % (name, fn.__name__), (lambda fn=fn, name=name: fit(lambda k=1.0: fn(name, k))))
    return cat


def build_items(cat):
    img = np.zeros((1024, 1024, 4), np.uint8)
    for i, (label, fn) in cat.items():
        t = i - 100
        a = fn()
        assert a.shape == (S, S, 4), (i, label, a.shape)
        y, x = (t // 16) * S, (t % 16) * S
        img[y:y + S, x:x + S] = a
    return img


def main():
    here = 'app__src__main__assets__atlas.png'
    src = sys.argv[1] if len(sys.argv) > 1 else here
    dst = sys.argv[2] if len(sys.argv) > 2 else src
    prefix = sys.argv[3] if len(sys.argv) > 3 else None
    cat = catalog()
    missing = [i for i in range(100, LAST + 1) if i not in cat and not (120 <= i)]
    missing += [i for i in range(120, LAST + 1) if i not in cat]
    if missing:
        raise SystemExit('no picture for ids: %s' % missing)
    extra = [i for i in cat if i < 100 or i > LAST]
    if extra:
        raise SystemExit('ids out of range: %s' % extra)
    old = Image.open(src).convert('RGBA')
    if old.size[0] != 1024 or old.size[1] not in (1024, 2048):
        raise SystemExit('unexpected atlas size %s' % (old.size,))
    world = old.crop((0, 0, 1024, 1024))
    items = Image.fromarray(build_items(cat), 'RGBA')
    out = Image.new('RGBA', (1024, 2048), (0, 0, 0, 0))
    out.paste(world, (0, 0))
    out.paste(items, (0, 1024))
    out.save(dst)
    print('wrote', dst, out.size, '%d item pictures' % len(cat))
    if prefix:
        ids = sorted(cat)
        arrs = [np.array(items.crop((((i - 100) % 16) * S, ((i - 100) // 16) * S, ((i - 100) % 16) * S + S, ((i - 100) // 16) * S + S))) for i in ids]
        for n, lo in enumerate(range(0, len(ids), 48)):
            sheet(arrs[lo:lo + 48], 8, '%s_%d.png' % (prefix, n), scale=3, labels=ids[lo:lo + 48])


if __name__ == '__main__':
    main()
