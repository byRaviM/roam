"""Turns the pictures from build.js into WebP files."""
import glob, os, sys
from concurrent.futures import ThreadPoolExecutor
from PIL import Image

folder, out, delay, *names = sys.argv[1:]


def pack(name):
    moving = name.endswith('*')
    name = name.rstrip('*')
    target = f'{out}/{name}.webp'
    if name == 'social-preview':  # GitHub takes PNG or JPG under 1 MB, not WebP.
        target = f'{out}/{name}.jpg'
        quality = 92
        while quality == 92 or os.path.getsize(target) > 950_000:
            Image.open(f'{folder}/{name}.png').convert('RGB').save(target, quality=quality, optimize=True)
            quality -= 4
    elif moving:
        frames = [Image.open(f).convert('RGBA') for f in sorted(glob.glob(f'{folder}/{name}-[0-9]*.png'))]
        frames[0].save(target, save_all=True, append_images=frames[1:], duration=int(delay), loop=0, quality=32, method=4, minimize_size=False, allow_mixed=True)
    else:
        Image.open(f'{folder}/{name}.png').save(target, quality=86, method=6)
    return f'{os.path.getsize(target) // 1024:>6} KB  {name}'


with ThreadPoolExecutor() as pool:
    print(*pool.map(pack, names), sep='\n')
