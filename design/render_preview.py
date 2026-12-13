#!/usr/bin/env python3
"""Render a deterministic visual-direction board for Lumina Weather.

This is a design preview, not a screenshot of the Android app. It mirrors the
same palette, glass recipe and information hierarchy used by the Compose UI so
the visual can be reviewed without a device.
"""
from __future__ import annotations

import math
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont
import numpy as np

ROOT = os.path.dirname(os.path.abspath(__file__))
W, H = 1600, 1100
S = 2
FONT_CN = r"C:\Windows\Fonts\msyh.ttc"
FONT_CN_BOLD = r"C:\Windows\Fonts\msyhbd.ttc"
FONT_NUM = os.path.join(ROOT, "..", "vendor", "Manrope-Variable.ttf")


def font(size: int, bold: bool = False, num: bool = False) -> ImageFont.FreeTypeFont:
    path = FONT_NUM if num else (FONT_CN_BOLD if bold else FONT_CN)
    if not os.path.exists(path):
        path = FONT_CN
    return ImageFont.truetype(path, size * S)


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def vertical_gradient(size, stops):
    w, h = size
    arr = np.zeros((h, w, 3), dtype=np.uint8)
    for y in range(h):
        t = y / max(1, h - 1)
        for i in range(len(stops) - 1):
            p0, p1 = i / (len(stops) - 1), (i + 1) / (len(stops) - 1)
            if p0 <= t <= p1:
                local = (t - p0) / max(1e-6, p1 - p0)
                arr[y, :, :] = lerp(stops[i], stops[i + 1], local)
                break
    return Image.fromarray(arr, "RGB")


def add_glow(img, center, radius, color, alpha=70):
    w, h = img.size
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse(
        [center[0] - radius, center[1] - radius, center[0] + radius, center[1] + radius],
        fill=color + (alpha,),
    )
    layer = layer.filter(ImageFilter.GaussianBlur(radius * 0.55))
    img.alpha_composite(layer)


def glass(img, box, radius, dark=True, alpha=None):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    shadow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(shadow)
    d.rounded_rectangle([x0, y0 + 10 * S, x1, y1 + 12 * S], radius=radius, fill=(0, 0, 0, 120 if dark else 45))
    shadow = shadow.filter(ImageFilter.GaussianBlur(22 * S))
    img.alpha_composite(shadow)

    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    top_alpha = alpha if alpha is not None else (38 if dark else 150)
    for yy in range(h):
        t = yy / max(1, h - 1)
        a = int(top_alpha * (1 - t * 0.55))
        ld.line([(0, yy), (w, yy)], fill=(255, 255, 255, a))
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, w - 1, h - 1], radius=radius, fill=255)
    layer.putalpha(Image.composite(layer.getchannel("A"), Image.new("L", (w, h), 0), mask))
    img.alpha_composite(layer, (x0, y0))

    d = ImageDraw.Draw(img)
    d.rounded_rectangle([x0, y0, x1, y1], radius=radius, outline=(255, 255, 255, 70 if dark else 160), width=max(1, S))
    d.line([(x0 + radius, y0 + 1), (x1 - radius, y0 + 1)], fill=(255, 255, 255, 80 if dark else 210), width=max(1, S))


def text(img, pos, value, size, color, bold=False, num=False, anchor="la"):
    d = ImageDraw.Draw(img)
    d.text(pos, value, font=font(size, bold, num), fill=color, anchor=anchor)


def cloud(img, center, w, h, color, blur=22):
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy = center
    d.ellipse([cx - w * 0.5, cy - h * 0.5, cx + w * 0.5, cy + h * 0.5], fill=color)
    d.ellipse([cx - w * 0.38, cy - h * 0.9, cx + w * 0.05, cy + h * 0.2], fill=color)
    d.ellipse([cx - w * 0.05, cy - h * 0.8, cx + w * 0.32, cy + h * 0.1], fill=color)
    layer = layer.filter(ImageFilter.GaussianBlur(blur * S))
    img.alpha_composite(layer)


def draw_rain(img, x0, y0, x1, y1, color=(185, 220, 255, 90), count=55):
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    rng = np.random.default_rng(17)
    for i in range(count):
        x = x0 + rng.random() * (x1 - x0)
        y = y0 + rng.random() * (y1 - y0)
        d.line([(x, y), (x - 2 * S, y + 10 * S)], fill=color, width=max(1, int(0.7 * S)))
    img.alpha_composite(layer)


def draw_snow(img, x0, y0, x1, y1, count=45):
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    rng = np.random.default_rng(37)
    for i in range(count):
        x = x0 + rng.random() * (x1 - x0)
        y = y0 + rng.random() * (y1 - y0)
        r = (0.8 + rng.random() * 1.6) * S
        d.ellipse([x - r, y - r, x + r, y + r], fill=(242, 252, 255, 160))
    img.alpha_composite(layer)


def draw_phone(dark: bool, x: int, y: int, w: int = 350, h: int = 760):
    img = Image.new("RGBA", (w * S, h * S), (0, 0, 0, 255))
    if dark:
        bg = vertical_gradient((w * S, h * S), [(6, 16, 29), (10, 32, 50), (18, 59, 74)])
        img.paste(bg, (0, 0))
        add_glow(img, (w * S * 0.18, h * S * 0.12), 240 * S, (127, 231, 212), 38)
        add_glow(img, (w * S * 0.92, h * S * 0.26), 260 * S, (124, 199, 255), 32)
        cloud(img, (w * S * 0.15, h * S * 0.38), 260 * S, 70 * S, (220, 238, 246, 50), 26)
        cloud(img, (w * S * 0.88, h * S * 0.46), 300 * S, 80 * S, (210, 230, 240, 42), 30)
        draw_snow(img, 0, 0, w * S, h * S, 38)
        fg = (244, 249, 251)
        sub = (184, 201, 212)
        glass_dark = True
    else:
        bg = vertical_gradient((w * S, h * S), [(223, 244, 250), (191, 228, 238), (248, 252, 251)])
        img.paste(bg, (0, 0))
        add_glow(img, (w * S * 0.22, h * S * 0.12), 250 * S, (255, 224, 166), 120)
        add_glow(img, (w * S * 0.88, h * S * 0.28), 240 * S, (143, 212, 255), 70)
        cloud(img, (w * S * 0.16, h * S * 0.36), 260 * S, 70 * S, (255, 255, 255, 130), 24)
        cloud(img, (w * S * 0.86, h * S * 0.44), 300 * S, 80 * S, (255, 255, 255, 115), 28)
        fg = (10, 26, 36)
        sub = (82, 102, 114)
        glass_dark = False

    d = ImageDraw.Draw(img)
    # status bar
    text(img, (20 * S, 18 * S), "9:41", 9, fg if dark else (20, 48, 60), bold=True)
    d.rounded_rectangle([w * S - 32 * S, 22 * S, w * S - 16 * S, 27 * S], 3 * S, outline=(fg if dark else (20, 48, 60)), width=S)
    # header
    text(img, (20 * S, 48 * S), "北京", 19, fg, bold=True)
    d.ellipse([20 * S, 51 * S, 26 * S, 57 * S], fill=(127, 231, 212) if dark else (12, 107, 99))
    text(img, (88 * S, 51 * S), "定位", 7, sub)
    # hero
    text(img, (18 * S, 74 * S), "-4", 86, fg, num=True)
    text(img, (124 * S, 88 * S), "°", 34, fg, num=True)
    # glyph sun/cloud
    d.ellipse([w * S - 82 * S, 92 * S, w * S - 50 * S, 124 * S], fill=(255, 209, 138))
    d.ellipse([w * S - 104 * S, 118 * S, w * S - 36 * S, 140 * S], fill=(245, 251, 255))
    d.ellipse([w * S - 98 * S, 110 * S, w * S - 72 * S, 132 * S], fill=(245, 251, 255))
    text(img, (20 * S, 160 * S), "多云", 14, fg, bold=True)
    text(img, (78 * S, 163 * S), "体感 -7°", 8, sub)
    text(img, (20 * S, 180 * S), "最高 -1°    最低 -8°    西北风 2 级", 7, sub)

    # minutely card
    gy = 202 * S
    glass(img, (18 * S, gy, w * S - 18 * S, gy + 78 * S), 18 * S, glass_dark)
    text(img, (32 * S, gy + 13 * S), "分钟级降水", 8, sub if dark else (70, 92, 104), bold=True)
    text(img, (w * S - 32 * S, gy + 14 * S), "未来 2 小时", 6, sub, anchor="ra")
    text(img, (32 * S, gy + 30 * S), "18 分钟后可能飘雪", 11, fg, bold=True)
    text(img, (32 * S, gy + 49 * S), "强度 0.3mm/h", 6, sub)
    # sparkline
    pts = []
    for i in range(9):
        xx = 196 * S + i * 13 * S
        yy = gy + 62 * S - (math.sin(i / 8 * math.pi) * 18 + (2 if i < 4 else 0)) * S
        pts.append((xx, yy))
    d.line(pts, fill=(127, 231, 212) if dark else (12, 107, 99), width=2 * S, joint="curve")

    # hourly
    hy = 298 * S
    text(img, (20 * S, hy), "24 小时", 9, fg, bold=True)
    text(img, (w * S - 20 * S, hy), "逐小时预报", 6, sub, anchor="ra")
    labels = ["现在", "13", "14", "15", "16", "17"]
    temps = ["-4°", "-3°", "-2°", "-3°", "-4°", "-5°"]
    for i in range(6):
        cx = 19 * S + i * 52 * S
        cy = hy + 18 * S
        fill = (127, 231, 212, 44) if i == 0 and dark else ((255, 255, 255, 24) if dark else (255, 255, 255, 120))
        d.rounded_rectangle([cx, cy, cx + 46 * S, cy + 88 * S], 14 * S, fill=fill, outline=(255, 255, 255, 50 if dark else 150), width=S)
        text(img, (cx + 23 * S, cy + 10 * S), labels[i], 6, sub, anchor="ma")
        d.ellipse([cx + 18 * S, cy + 28 * S, cx + 28 * S, cy + 38 * S], fill=(255, 209, 138))
        d.ellipse([cx + 13 * S, cy + 38 * S, cx + 33 * S, cy + 46 * S], fill=(244, 251, 255))
        text(img, (cx + 23 * S, cy + 58 * S), temps[i], 10, fg, bold=True, anchor="ma")
        text(img, (cx + 23 * S, cy + 74 * S), "10%", 5, (143, 199, 255), anchor="ma")

    # daily
    dy = 416 * S
    text(img, (20 * S, dy), "未来 10 天", 9, fg, bold=True)
    text(img, (w * S - 20 * S, dy), "温度区间", 6, sub, anchor="ra")
    glass(img, (18 * S, dy + 15 * S, w * S - 18 * S, dy + 150 * S), 18 * S, glass_dark)
    rows = [("今天", "多云", "-1°", "-8°", 0.42, 0.78), ("周日", "小雪", "-2°", "-9°", 0.36, 0.72), ("周一", "晴", "1°", "-7°", 0.55, 0.86)]
    for i, row in enumerate(rows):
        ry = dy + 27 * S + i * 40 * S
        text(img, (32 * S, ry), row[0], 8, fg, bold=True)
        text(img, (32 * S, ry + 10 * S), row[1], 6, sub)
        d.ellipse([78 * S, ry + 6 * S, 92 * S, ry + 20 * S], fill=(255, 209, 138) if i == 2 else (240, 248, 252))
        if i == 1:
            d.ellipse([86 * S, ry + 15 * S, 96 * S, ry + 22 * S], fill=(230, 250, 255))
        d.rounded_rectangle([108 * S, ry + 11 * S, 244 * S, ry + 14 * S], 2 * S, fill=(255, 255, 255, 30 if dark else 70))
        d.rounded_rectangle([108 * S + int(136 * row[4]) * S, ry + 11 * S, 108 * S + int(136 * row[5]) * S, ry + 14 * S], 2 * S, fill=(255, 209, 138))
        text(img, (250 * S, ry + 2 * S), row[2], 7, fg, anchor="ra", bold=True)
        text(img, (250 * S, ry + 14 * S), row[3], 7, sub, anchor="ra")
        if i < 2:
            d.line([(30 * S, ry + 31 * S), (w * S - 30 * S, ry + 31 * S)], fill=(255, 255, 255, 18 if dark else 40))

    # aqi + sun
    ay = 590 * S
    glass(img, (18 * S, ay, 168 * S, ay + 82 * S), 18 * S, glass_dark)
    text(img, (30 * S, ay + 11 * S), "空气质量", 6, sub)
    text(img, (30 * S, ay + 24 * S), "42", 28, fg, num=True)
    text(img, (80 * S, ay + 38 * S), "优", 7, (127, 231, 212) if dark else (12, 107, 99), bold=True)
    for i in range(7):
        bh = (8 + i * 2) * S
        d.rounded_rectangle([30 * S + i * 12 * S, ay + 74 * S - bh, 36 * S + i * 12 * S, ay + 74 * S], 2 * S, fill=(127, 231, 212, 130))
    glass(img, (176 * S, ay, w * S - 18 * S, ay + 82 * S), 18 * S, glass_dark)
    text(img, (188 * S, ay + 11 * S), "日出 · 日落", 6, sub)
    d.arc([190 * S, ay + 25 * S, w * S - 30 * S, ay + 70 * S], 180, 360, fill=(255, 209, 138), width=2 * S)
    d.ellipse([282 * S, ay + 26 * S, 290 * S, ay + 34 * S], fill=(255, 209, 138))
    text(img, (188 * S, ay + 63 * S), "07:26", 6, sub)
    text(img, (w * S - 30 * S, ay + 63 * S), "16:52", 6, sub, anchor="ra")

    # nav
    ny = h * S - 62 * S
    glass(img, (18 * S, ny, w * S - 18 * S, ny + 48 * S), 24 * S, glass_dark, alpha=70 if dark else 150)
    items = ["天气", "城市", "趋势", "我的"]
    for i, item in enumerate(items):
        cx = 18 * S + (w * S - 36 * S) / 4 * (i + 0.5)
        if i == 0:
            d.rounded_rectangle([cx - 34 * S, ny + 6 * S, cx + 34 * S, ny + 42 * S], 18 * S, fill=(127, 231, 212, 210))
            text(img, (cx, ny + 24 * S), item, 7, (4, 33, 28), anchor="ma", bold=True)
        else:
            text(img, (cx, ny + 24 * S), item, 7, sub, anchor="ma")

    # home bar
    d.rounded_rectangle([w * S / 2 - 50 * S, h * S - 11 * S, w * S / 2 + 50 * S, h * S - 7 * S], 3 * S, fill=(255, 255, 255, 120))
    return img


def main():
    canvas = Image.new("RGBA", (W * S, H * S), (5, 9, 15, 255))
    # ambient background
    bg = vertical_gradient((W * S, H * S), [(5, 9, 15), (8, 21, 34), (5, 10, 16)])
    canvas.paste(bg, (0, 0))
    add_glow(canvas, (W * S * 0.12, H * S * 0.05), 520 * S, (38, 91, 112), 70)
    add_glow(canvas, (W * S * 0.95, H * S * 0.18), 460 * S, (98, 74, 160), 45)

    d = ImageDraw.Draw(canvas)
    text(canvas, (70 * S, 52 * S), "LUMINA WEATHER  /  VISUAL DIRECTION v1.0", 10, (127, 231, 212), bold=True)
    text(canvas, (70 * S, 78 * S), "浮光天气", 44, (242, 251, 255), bold=True)
    text(canvas, (70 * S, 136 * S), "把天气，做成一块会呼吸的玻璃。", 16, (190, 214, 226))
    text(canvas, (70 * S, 170 * S), "液态玻璃 · 动态天空 · 深浅双主题 · 克制的信息密度", 10, (125, 151, 166))

    # left notes
    nx, ny = 70 * S, 236 * S
    notes = [
        ("01 / 玻璃有三层", "背景采样 + 模糊/折射，渐变底色，1dp 高光描边与顶部内侧高光。"),
        ("02 / 天空是主角", "天气码 + 昼夜决定天空色；雨雪是 Canvas 粒子，不是 GIF。"),
        ("03 / 信息分层", "第一眼温度，第二眼两小时降水，第三眼 10 天与空气。"),
        ("04 / 深色不是反色", "深色是深夜海面，浅色是晨雾玻璃；两套 sky palette 分别调过。"),
    ]
    for i, (title, body) in enumerate(notes):
        yy = ny + i * 88 * S
        d.rounded_rectangle([nx, yy, nx + 2 * S, yy + 58 * S], 2 * S, fill=(127, 231, 212, 120))
        text(canvas, (nx + 16 * S, yy), title, 12, (238, 249, 253), bold=True)
        # simple wrap
        text(canvas, (nx + 16 * S, yy + 22 * S), body[:27], 8, (143, 168, 181))
        if len(body) > 27:
            text(canvas, (nx + 16 * S, yy + 36 * S), body[27:], 8, (143, 168, 181))

    # palette
    py = 610 * S
    text(canvas, (nx, py), "PALETTE", 9, (213, 232, 240), bold=True)
    colors = [(6, 16, 29), (10, 32, 50), (18, 59, 74), (127, 231, 212), (124, 199, 255), (255, 209, 138), (183, 164, 255)]
    for i, c in enumerate(colors):
        d.rounded_rectangle([nx + i * 42 * S, py + 18 * S, nx + i * 42 * S + 32 * S, py + 50 * S], 10 * S, fill=c + (255,), outline=(255, 255, 255, 26), width=S)

    # type
    ty = 690 * S
    text(canvas, (nx, ty), "TYPE SCALE", 9, (213, 232, 240), bold=True)
    text(canvas, (nx, ty + 22 * S), "-4°", 38, (245, 251, 255), num=True)
    text(canvas, (nx + 96 * S, ty + 36 * S), "DISPLAY", 6, (112, 135, 150))
    text(canvas, (nx, ty + 72 * S), "未来 10 天", 15, (232, 244, 250), bold=True)
    text(canvas, (nx + 112 * S, ty + 78 * S), "H1", 6, (112, 135, 150))
    text(canvas, (nx, ty + 100 * S), "体感 -7° · 西北风 2 级", 9, (176, 199, 211))
    text(canvas, (nx, ty + 120 * S), "BODY / 12–15sp", 6, (112, 135, 150))

    # phones
    phone_dark = draw_phone(True, 520, 150)
    phone_light = draw_phone(False, 920, 150)
    # frames
    for px, ph in [(520, phone_dark), (920, phone_light)]:
        frame = Image.new("RGBA", (ph.width + 16 * S, ph.height + 16 * S), (0, 0, 0, 0))
        fd = ImageDraw.Draw(frame)
        fd.rounded_rectangle([0, 0, frame.width - 1, frame.height - 1], 48 * S, fill=(8, 11, 15, 255), outline=(255, 255, 255, 26), width=2 * S)
        frame.alpha_composite(ph, (8 * S, 8 * S))
        canvas.alpha_composite(frame, (px * S - 8 * S, 150 * S - 8 * S))
        d = ImageDraw.Draw(canvas)
        d.rounded_rectangle([px * S + 118 * S, 146 * S, px * S + 232 * S, 162 * S], 8 * S, fill=(3, 5, 8, 255))
    text(canvas, (520 * S + 175 * S, 914 * S), "DARK · 深海夜色", 9, (109, 130, 144), anchor="ma")
    text(canvas, (920 * S + 175 * S, 914 * S), "LIGHT · 晨雾玻璃", 9, (109, 130, 144), anchor="ma")

    # footer
    d.line([(70 * S, 1032 * S), (W * S - 70 * S, 1032 * S)], fill=(255, 255, 255, 22), width=S)
    text(canvas, (70 * S, 1054 * S), "浮光天气 / Lumina Weather · Visual Direction v1.0 · 2026-12", 8, (90, 111, 124))
    text(canvas, (W * S - 70 * S, 1054 * S), "Glass · Sky · Calm · Canvas 实时绘制", 8, (90, 111, 124), anchor="ra")

    out = canvas.resize((W, H), Image.LANCZOS).convert("RGB")
    path = os.path.join(ROOT, "preview.png")
    out.save(path, quality=94)
    print(path, out.size)


if __name__ == "__main__":
    main()
