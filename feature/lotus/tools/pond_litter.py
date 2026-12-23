"""Makes what lies about in the pond: fallen leaves, twigs and water weed, the light on its bottom, the bottom and grass.

Usage: python pond_litter.py <drawable folder> [<photo of the bottom> [<photo of grass>]]   (needs numpy and Pillow)
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SIZE, FINE = 320, 4  # pixels of a picture, and how much finer it is painted
N = SIZE * FINE
Y, X = np.mgrid[0:N, 0:N] / N * 2 - 1


def noise(rng, height, width, size, rough=0.55):
    """Random hills about [size] pixels wide, with ever smaller ones on them."""
    far = np.hypot(np.fft.fftfreq(width)[None, :], np.fft.fftfreq(height)[:, None])
    total, share = np.zeros((height, width)), 1.0
    while size > 2:
        hills = np.fft.ifft2(np.fft.fft2(rng.standard_normal(total.shape)) * np.exp(-((far * size) ** 2))).real
        total += share * hills / hills.std()
        size, share = size / 2, share * rough
    return total / total.std()


def step(value, low, high):
    t = np.clip((value - low) / (high - low), 0, 1)
    return t * t * (3 - 2 * t)


def mix(a, b, share):
    return a + (np.array(b, float) - a) * share[..., None]


def save(color, cover, path, size=SIZE):
    """With a soft shadow on the water."""
    cover = (np.clip(cover, 0, 1) * 255).astype("uint8")
    shadow = Image.fromarray(np.roll(cover, (N // 45, N // 70), (0, 1))).filter(ImageFilter.GaussianBlur(N / 90))
    under = np.zeros((N, N, 4), "uint8")
    under[..., :3] = (4, 26, 28)
    under[..., 3] = np.asarray(shadow) * 0.38
    over = np.dstack([np.clip(color, 0, 255).astype("uint8"), cover])
    picture = Image.alpha_composite(Image.fromarray(under), Image.fromarray(over))
    picture.resize((size, size), Image.LANCZOS).save(path, quality=86, method=6)


def leaf(path, seed, young, old, wide, bend):
    rng = np.random.default_rng(seed)
    along = (X + 0.72) / 1.55  # 0 at the stem, 1 at the tip
    aside = Y - bend * (X**2 - 0.3)
    inside = np.clip(along, 0, 1)
    ragged = 1 + 0.035 * noise(rng, N, N, N / 14)
    half = wide * np.sin(np.pi * inside**0.8) ** 0.85 * (1 - 0.25 * inside) * ragged + 1e-6
    across = np.abs(aside) / half
    cover = step(1 - across, 0, 0.03) * (along > 0) * (along < 1)

    blotch, grain = noise(rng, N, N, N / 5), noise(rng, N, N, N / 60)
    color = mix(np.ones((N, N, 3)) * young, old, step(blotch + 1.3 * across + 0.4 * inside, 0.3, 2.4))
    color = mix(color, np.array(old) * 0.55, 0.75 * step(noise(rng, N, N, N / 22), 1.5, 2.3))
    veins = np.abs((inside * 9 - across * 1.5 * half / wide + 0.3 * (aside > 0)) % 1 - 0.5)
    middle = step(0.017 * (1.25 - inside) - np.abs(aside), -0.004, 0.004)
    light = 1 + 0.10 * (veins - 0.25) * 2 + 0.045 * grain - 0.16 * across**3
    light += 0.13 * np.where(aside < 0, 1, -1) * step(np.abs(aside), 0, 0.09)  # folded a little along the middle
    color *= light[..., None]
    color = mix(color, np.array(young) * 1.12, 0.5 * step(veins, 0.44, 0.49) * (1 - across))
    color = mix(color, np.array(young) * 1.18, 0.8 * middle)

    stem = step(0.016 - np.abs(aside), -0.003, 0.004) * (X > -0.93) * (along <= 0.02)
    save(mix(color, np.array(old) * 0.7, stem), np.maximum(cover, stem), path)


def lotus_leaf(photo, path):
    """The photo of a leaf in a fresher green, with its notch and with veins from the middle to the edge."""
    rng = np.random.default_rng(6)
    picture = np.asarray(Image.open(photo).convert("RGBA").resize((N, N), Image.LANCZOS)).astype(float)
    far, turn = np.hypot(X, Y), np.arctan2(Y, X)
    grain = picture[..., :3].mean(2)
    grain = grain - np.asarray(Image.fromarray(grain.astype("uint8")).filter(ImageFilter.GaussianBlur(N / 24)))
    veins = np.abs(((turn + 0.05 * noise(rng, N, N, N / 6)) / (2 * np.pi) * 19) % 1 - 0.5) * 2
    vein = step(1 - veins, 0, 0.022 / np.maximum(far, 0.05)) * -1 + 1
    color = mix(np.ones((N, N, 3)) * (98, 156, 74), (62, 122, 62), step(far + 0.12 * noise(rng, N, N, N / 5), 0.2, 1.0))
    color = mix(color, (150, 192, 112), 0.55 * vein * step(0.97 - far, 0, 0.3))
    color = color * (1 + 0.06 * np.cos(turn * 19) * far + 0.10 * (-X - Y) / 2)[..., None] + 0.9 * grain[..., None]
    edge = 0.90 + 0.018 * np.sin(5 * turn) + 0.012 * np.sin(11 * turn + 1)
    notch = step(np.abs(turn) - 0.17 * (0.35 + far), 0, 0.02)
    save(color, step(edge - far, 0, 0.012) * np.where(far < 0.06, 1, notch), path, 640)


def twig(path, seed, bark, branches):
    rng = np.random.default_rng(seed)
    cover, shade = np.zeros((N, N)), np.zeros((N, N))
    walks = [(np.array([-0.88, 0.08]), 0.0, 1.76, 0.055)]
    for at, turn, length, thick in branches:
        walks.append((at, turn, length, thick))
    main = None
    for at, turn, length, thick in walks:
        at = np.array([-0.88 + 1.76 * at, 0.0]) if main is not None else at
        if main is not None:
            at = main[np.argmin(np.abs(main[:, 0] - at[0]))]
        steps, points = 90, [np.array(at, float)]
        wander = np.cumsum(rng.normal(0, 0.045, steps))
        for k in range(steps):
            angle = turn + wander[k] - wander[0]
            points.append(points[-1] + length / steps * np.array([np.cos(angle), np.sin(angle)]))
        points = np.array(points)
        main = points if main is None else main
        for k, (px, py) in enumerate(points):
            r = thick * (1 - 0.72 * k / steps) * (1 + 0.10 * np.sin(k * 0.9 + seed) ** 8 * 3)
            box = (slice(*np.clip(((np.array([py - r, py + r]) + 1) * N / 2 + [-2, 3]).astype(int), 0, N)),
                   slice(*np.clip(((np.array([px - r, px + r]) + 1) * N / 2 + [-2, 3]).astype(int), 0, N)))
            dx, dy = X[box] - px, Y[box] - py
            near = step(1 - np.hypot(dx, dy) / r, 0, 0.12)
            shade[box] = np.where(near > 0.3, -(dy * 0.85 + dx * 0.3) / r, shade[box])
            cover[box] = np.maximum(cover[box], near)
    grain = noise(rng, N, N, N / 45)
    color = np.ones((N, N, 3)) * bark * (1 + 0.42 * shade + 0.10 * grain)[..., None]
    save(mix(color, (126, 138, 104), 0.45 * step(noise(rng, N, N, N / 12), 0.9, 1.8)), cover, path)


def blade(draw, rng, root, turn, length, thick, color):
    """One leaf from [root] outwards, bent by the water, thin at both ends and lighter towards its tip."""
    steps, at, bend = 26, np.array(root, float), rng.normal(0, 0.55)
    left, right = [], []
    for k in range(steps + 1):
        t = k / steps
        angle = turn + bend * t + 0.25 * np.sin(5 * t + bend * 9)
        side = np.array([-np.sin(angle), np.cos(angle)]) * thick * (0.35 + 0.65 * np.sin(np.pi * min(t + 0.12, 1)))
        side = side * min(1, (1 - t) * 5)
        left.append(at + side)
        right.append(at - side)
        at = at + np.array([np.cos(angle), np.sin(angle)]) * length / steps
    for k in range(steps):
        light = 0.70 + 0.42 * k / steps
        for one, two, share in ((left, right, 1.0), (right, None, 0.78)):
            other = two or [(a + b) / 2 for a, b in zip(left, right)]
            shape = [one[k], one[k + 1], other[k + 1], other[k]]
            draw.polygon([tuple((p + 1) * N / 2) for p in shape], tuple(int(c * light * share) for c in color) + (255,))


def weed(path, seed, blades, length, thick, colors, root=(0, 0), turns=(0, 2 * np.pi), bush=None):
    """Grass from above: the lower blades are darker, and each layer throws a shadow on the one below.

    It grows around [root], in directions between both [turns]. The leaves of a [bush] are all over it: that
    is how far it reaches in each direction, or its number of branches.
    """
    rng = np.random.default_rng(seed)
    clump, layers = Image.new("RGBA", (N, N)), 6
    for layer in range(layers):
        picture = Image.new("RGBA", (N, N))
        draw = ImageDraw.Draw(picture)
        for _ in range(blades // layers):
            reach = length * rng.uniform(0.55, 1) * (1 - 0.06 * layer)
            color = np.array(colors[rng.integers(len(colors))]) * (0.68 + 0.32 * layer / (layers - 1))
            start = np.array(root) + rng.normal(0, 0.08, 2)
            turn = rng.uniform(*turns)
            if callable(bush):
                out = (1 - 0.11 * layer) * rng.uniform(0, 1) ** 0.5
                aim = np.array([np.cos(turn), np.sin(turn)])
                start = out * bush(turn) * aim - 0.05 * aim
                turn += rng.normal(0, 0.6)
            elif bush:
                branch = rng.integers(bush)
                out = rng.uniform(0, 0.55 + 0.22 * np.sin(branch * 2.3) ** 2) * (1 - 0.06 * layer)
                along = 2 * np.pi * branch / bush + 0.5 * np.sin(branch * 4.1) + 0.8 * out * np.cos(branch * 1.7)
                start = out * np.array([np.cos(along), np.sin(along)]) + rng.normal(0, 0.012, 2)
                turn = along + rng.choice((-0.75, 0, 0.75)) + rng.normal(0, 0.2)
                reach *= 1.15 - 0.6 * out
            blade(draw, rng, start, turn, reach, thick * rng.uniform(0.7, 1.2), color)
        cover = np.asarray(picture)[..., 3]
        under = np.zeros((N, N, 4), "uint8")
        under[..., :3] = (3, 40, 34)
        moved = Image.fromarray(np.roll(cover, (N // 60, N // 90), (0, 1))).filter(ImageFilter.GaussianBlur(N / 110))
        under[..., 3] = np.asarray(moved) * 0.35
        clump = Image.alpha_composite(Image.alpha_composite(clump, Image.fromarray(under)), picture)
    result = np.asarray(clump).astype(float)
    result[..., :3] = result[..., :3] * 0.84 + np.array((14, 100, 96)) * 0.16  # seen through some water
    result = Image.fromarray(result.astype("uint8")).resize((720, 720), Image.LANCZOS)
    result.save(path, quality=80, method=6)


def grass(photo, path):
    """The blades of a clump from its [photo] on white, without the roots."""
    picture = np.asarray(Image.open(photo).convert("RGB")).astype(float)
    cover = step(255 - picture.min(2), 25, 150)
    color = (picture - 255 * (1 - cover[..., None])) / np.maximum(cover, 0.05)[..., None]
    height, width = cover.shape
    down, across = np.mgrid[0:height, 0:width] / np.array((height, width))[:, None, None]
    # Roots are brown or black. Below where the blades start, only what is green stays, and nothing in the middle.
    green = step(color[..., 1] - np.maximum(color[..., 0], color[..., 2]), 25, 55)
    cover *= 1 - (1 - green) * step(down, 0.46, 0.53)
    cover *= step(np.hypot((across - 0.495) / 0.15, (down - 0.61) / 0.08), 0.8, 1.35) * step(0.66 - down, 0, 0.03)
    color = np.clip(color, 0, 255) * 0.84 + np.array((14, 100, 96)) * 0.16  # seen through some water
    blades = Image.fromarray(np.dstack([color, cover * 255]).astype("uint8"))
    blades = blades.crop(blades.getchannel("A").point(lambda a: 255 * (a > 40)).getbbox())
    size = 660 / max(blades.size)
    blades = blades.resize((round(blades.width * size), round(blades.height * size)), Image.BICUBIC)
    clump = Image.new("RGBA", (720, 720), (3, 40, 34, 0))
    corner = ((720 - blades.width) // 2, (720 - blades.height) // 2)
    shade = Image.new("L", clump.size)
    shade.paste(blades.getchannel("A"), (corner[0] + 8, corner[1] + 12))
    clump.putalpha(shade.filter(ImageFilter.GaussianBlur(6)).point(lambda a: int(a * 0.35)))
    clump.alpha_composite(blades, corner)
    clump.save(path, quality=80, method=6)


def bottom(photo, path):
    """The middle of the [photo] of the stones, upright and a little taller than the pond."""
    picture = Image.open(photo).convert("RGB").transpose(Image.ROTATE_90)
    height = picture.width * 4 // 3
    top = (picture.height - height) // 2
    picture.crop((0, top, picture.width, top + height)).resize((2048, 2731), Image.LANCZOS).save(
        path, quality=74, method=6)


def sunlight(folder, count=40, width=240, height=320, fine=4):
    """The net of light under small waves, in [count] pictures that repeat without a seam. Mid gray changes nothing.

    Rays of the sun fall on a grid of points on the water. Its slope bends them, and where many meet it is bright.
    """
    rng = np.random.default_rng(7)
    rows, columns = np.mgrid[0:height * fine, 0:width * fine] / fine
    waves = []
    while len(waves) < 26:
        across, down = rng.integers(-7, 8), rng.integers(-9, 10)
        size = np.hypot(across / width, down / height)  # waves in a pixel
        if 0.008 < size < 0.031:
            turns = rng.choice((-1, 1)) * (1 if size < 0.02 else 2)
            waves.append((across / width, down / height, turns, rng.uniform(0, 1), 0.0115 / size**1.1))
    for number in range(count):
        x, y = columns.copy(), rows.copy()
        for across, down, turns, start, high in waves:
            slope = np.sin(2 * np.pi * (across * columns + down * rows + turns * number / count + start)) * high
            x += slope * across / np.hypot(across, down)
            y += slope * down / np.hypot(across, down)
        # Each ray is shared by the four pixels around it.
        light = np.zeros(width * height)
        left, top = np.floor(x).astype(int), np.floor(y).astype(int)
        for right in (0, 1):
            for low in (0, 1):
                share = (1 - np.abs(x - left - right)) * (1 - np.abs(y - top - low))
                place = (top + low) % height * width + (left + right) % width
                light += np.bincount(place.ravel(), share.ravel(), width * height)
        light = light.reshape(height, width) / fine**2
        light = (light + sum(np.roll(light, (a, b), (0, 1)) for a, b in ((0, 1), (0, -1), (1, 0), (-1, 0)))) / 5
        gray = 0.40 + 0.30 * np.clip(light - 0.6, 0, None) ** 0.9
        color = np.dstack([gray, gray * 1.08, gray * 1.07])  # turquoise, as in a clear sea
        picture = Image.fromarray(np.clip(color * 255, 0, 235).astype("uint8"))
        picture.save(folder / f"pond_light_{number:02}.webp", quality=80, method=6)


folder = Path(sys.argv[1])
leaf(folder / "litter_leaf_gold.webp", 3, (206, 160, 74), (150, 88, 36), 0.40, 0.10)
leaf(folder / "litter_leaf_brown.webp", 8, (158, 108, 66), (92, 58, 36), 0.34, -0.16)
leaf(folder / "litter_leaf_green.webp", 21, (142, 150, 72), (148, 116, 48), 0.30, 0.06)
lotus_leaf(folder / "lotus_leaf.webp", folder / "litter_lotus_leaf.webp")
twig(folder / "litter_twig_long.webp", 5, (112, 84, 60), ((0.45, -0.7, 0.42, 0.03), (0.68, 0.6, 0.3, 0.024)))
twig(folder / "litter_twig_forked.webp", 14, (98, 78, 62), ((0.35, 0.75, 0.6, 0.034), (0.6, -0.6, 0.45, 0.027)))
greens = ((86, 164, 74), (66, 142, 70), (116, 180, 86))
weed(folder / "weed_tuft.webp", 4, 150, 0.90, 0.016, greens)
green = ((20, 66, 36), (14, 52, 32), (32, 82, 42))
olive = ((88, 96, 36), (70, 80, 30), (110, 114, 48))
blue = ((22, 84, 78), (16, 66, 66), (40, 108, 94))
red = ((112, 48, 44), (88, 36, 38), (138, 68, 54))


def oval(turn):
    return 0.27 / np.sqrt((0.27 / 0.74 * np.cos(turn)) ** 2 + np.sin(turn) ** 2) * (1 + 0.10 * np.sin(7 * turn))


weed(folder / "bush_round_green.webp", 16, 900, 0.25, 0.036, green, bush=lambda turn: 0.68 + 0.08 * np.sin(3 * turn))
weed(folder / "bush_round_olive.webp", 17, 800, 0.20, 0.050, olive, bush=lambda turn: 0.62 + 0.15 * np.sin(5 * turn))
weed(folder / "bush_long_green.webp", 18, 700, 0.22, 0.030, green, bush=oval)
weed(folder / "bush_long_blue.webp", 19, 700, 0.26, 0.018, blue, bush=oval)
weed(folder / "bush_loose_green.webp", 20, 620, 0.21, 0.028, green, bush=9)
weed(folder / "bush_loose_red.webp", 23, 560, 0.19, 0.034, red, bush=7)
sunlight(folder)
if len(sys.argv) > 2:
    bottom(sys.argv[2], folder / "pond_bottom.webp")
if len(sys.argv) > 3:
    grass(sys.argv[3], folder / "weed_flowing.webp")
