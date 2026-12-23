from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "output" / "points-economy-model.png"

W, H = 1800, 1140
SCALE = 1


def font(size: int, bold: bool = False, kai: bool = False) -> ImageFont.FreeTypeFont:
    candidates = []
    if kai:
        candidates += [r"C:\Windows\Fonts\simkai.ttf", r"C:\Windows\Fonts\STKAITI.TTF"]
    if bold:
        candidates += [r"C:\Windows\Fonts\msyhbd.ttc", r"C:\Windows\Fonts\simhei.ttf"]
    candidates += [r"C:\Windows\Fonts\NotoSansSC-VF.ttf", r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"]
    for path in candidates:
        if Path(path).exists():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


F_TITLE = font(68, bold=True, kai=True)
F_H1 = font(36, bold=True, kai=True)
F_H2 = font(29, bold=True)
F_BODY = font(24)
F_SMALL = font(19)
F_TINY = font(16)


def text_box(draw: ImageDraw.ImageDraw, text: str, fnt: ImageFont.FreeTypeFont):
    return draw.multiline_textbbox((0, 0), text, font=fnt, spacing=6)


def wrap_text(draw: ImageDraw.ImageDraw, text: str, fnt: ImageFont.FreeTypeFont, max_width: int):
    lines = []
    for para in text.splitlines() or [""]:
        line = ""
        for ch in para:
            candidate = f"{line}{ch}"
            if not line or draw.textlength(candidate, font=fnt) <= max_width:
                line = candidate
            else:
                lines.append(line)
                line = ch
        if line:
            lines.append(line)
    return lines


def draw_wrapped(
    draw: ImageDraw.ImageDraw,
    xy,
    text: str,
    size: int,
    fill=(20, 42, 56),
    bold: bool = False,
    kai: bool = False,
    align: str = "left",
    valign: str = "top",
    min_size: int = 12,
    spacing: int = 5,
):
    x1, y1, x2, y2 = xy
    max_w = max(8, x2 - x1)
    max_h = max(8, y2 - y1)
    chosen = font(size, bold=bold, kai=kai)
    chosen_lines = [text]

    for current_size in range(size, min_size - 1, -1):
        candidate = font(current_size, bold=bold, kai=kai)
        lines = wrap_text(draw, text, candidate, max_w)
        bbox = text_box(draw, "\n".join(lines), candidate)
        tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
        chosen = candidate
        chosen_lines = lines
        if tw <= max_w and th <= max_h:
            break

    text = "\n".join(chosen_lines)
    bbox = text_box(draw, text, chosen)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    if align == "center":
        x = x1 + (max_w - tw) / 2
    elif align == "right":
        x = x2 - tw
    else:
        x = x1
    if valign == "middle":
        y = y1 + (max_h - th) / 2
    elif valign == "bottom":
        y = y2 - th
    else:
        y = y1
    draw.multiline_text((x, y), text, font=chosen, fill=fill, spacing=spacing, align=align)
    return chosen, chosen_lines


def rough_line(draw: ImageDraw.ImageDraw, points, fill, width=4, jitter=2, passes=2):
    rng = random.Random(7)
    for _ in range(passes):
        pts = []
        for x, y in points:
            pts.append((x + rng.uniform(-jitter, jitter), y + rng.uniform(-jitter, jitter)))
        draw.line(pts, fill=fill, width=width, joint="curve")


def rough_round_rect(
    draw: ImageDraw.ImageDraw,
    xy,
    radius: int,
    fill,
    outline,
    width=4,
    jitter=2,
):
    draw.rounded_rectangle(xy, radius=radius, fill=fill)
    x1, y1, x2, y2 = xy
    rng = random.Random(int(x1 + y1 + x2 + y2))
    for inset in (0, 3):
        box = (
            x1 + inset + rng.uniform(-jitter, jitter),
            y1 + inset + rng.uniform(-jitter, jitter),
            x2 - inset + rng.uniform(-jitter, jitter),
            y2 - inset + rng.uniform(-jitter, jitter),
        )
        draw.rounded_rectangle(box, radius=radius, outline=outline, width=width)


def centered(draw, xy, text, fnt, fill=(20, 42, 56)):
    size = getattr(fnt, "size", 24)
    draw_wrapped(draw, xy, text, size, fill=fill, align="center", valign="middle", min_size=12)


def arrow(draw, start, end, color, width=6, dashed=False, curve=0):
    sx, sy = start
    ex, ey = end
    if curve:
        mx = (sx + ex) / 2
        my = (sy + ey) / 2 - curve
        pts = []
        steps = 30
        for i in range(steps + 1):
            t = i / steps
            x = (1 - t) ** 2 * sx + 2 * (1 - t) * t * mx + t**2 * ex
            y = (1 - t) ** 2 * sy + 2 * (1 - t) * t * my + t**2 * ey
            pts.append((x, y))
    else:
        pts = [start, end]

    if dashed:
        for i in range(0, len(pts) - 1, 3):
            rough_line(draw, pts[i : min(i + 2, len(pts))], color, width=width, jitter=1, passes=1)
    else:
        rough_line(draw, pts, color, width=width, jitter=1.5, passes=2)

    angle = math.atan2(ey - pts[-2][1], ex - pts[-2][0])
    head = 18
    left = (ex - head * math.cos(angle - math.pi / 6), ey - head * math.sin(angle - math.pi / 6))
    right = (ex - head * math.cos(angle + math.pi / 6), ey - head * math.sin(angle + math.pi / 6))
    draw.polygon([end, left, right], fill=color)


def coin(draw, cx, cy, r, label="+", fill="#ffd75e", outline="#a16908"):
    draw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=fill, outline=outline, width=4)
    draw.ellipse((cx - r + 8, cy - r + 8, cx + r - 8, cy + r - 8), outline="#f29f24", width=3)
    centered(draw, (cx - r, cy - r, cx + r, cy + r), label, font(max(18, int(r * 0.82)), bold=True), fill="#55370a")


def simple_icon(draw, kind, box, color):
    x1, y1, x2, y2 = box
    cx, cy = (x1 + x2) / 2, (y1 + y2) / 2
    if kind == "chat":
        draw.rounded_rectangle((x1 + 8, y1 + 12, x2 - 8, y2 - 18), radius=12, outline=color, width=4)
        draw.polygon([(cx - 10, y2 - 18), (cx - 2, y2 - 4), (cx + 8, y2 - 18)], fill="white", outline=color)
        for dx in (-18, 0, 18):
            draw.ellipse((cx + dx - 4, cy - 2, cx + dx + 4, cy + 6), fill=color)
    elif kind == "course":
        draw.rectangle((x1 + 13, y1 + 10, cx - 2, y2 - 9), outline=color, width=4)
        draw.rectangle((cx + 2, y1 + 10, x2 - 13, y2 - 9), outline=color, width=4)
        rough_line(draw, [(cx, y1 + 14), (cx, y2 - 8)], color, width=3)
    elif kind == "ppt":
        draw.rounded_rectangle((x1 + 11, y1 + 10, x2 - 11, y2 - 12), radius=6, outline=color, width=4)
        pad = max(8, int((x2 - x1) * 0.22))
        draw.rectangle((x1 + pad, y1 + 22, x2 - pad, y1 + 29), fill=color)
        draw.ellipse((cx - 10, cy, cx + 10, cy + 20), outline=color, width=4)
    elif kind == "mind":
        for px, py in [(cx, y1 + 22), (x1 + 21, y2 - 24), (x2 - 21, y2 - 24)]:
            draw.ellipse((px - 12, py - 12, px + 12, py + 12), outline=color, width=4)
        rough_line(draw, [(cx, y1 + 34), (x1 + 21, y2 - 36)], color, width=3)
        rough_line(draw, [(cx, y1 + 34), (x2 - 21, y2 - 36)], color, width=3)
    elif kind == "exam":
        draw.rounded_rectangle((x1 + 17, y1 + 8, x2 - 17, y2 - 8), radius=4, outline=color, width=4)
        for yy in (y1 + 24, y1 + 40, y1 + 56):
            draw.line((x1 + 29, yy, x2 - 28, yy), fill=color, width=3)
        draw.line((x2 - 45, y2 - 30, x2 - 35, y2 - 20), fill="#39a85a", width=5)
        draw.line((x2 - 35, y2 - 20, x2 - 20, y2 - 42), fill="#39a85a", width=5)
    else:
        draw.polygon([(cx, y1 + 8), (x2 - 12, cy - 1), (cx, y2 - 8), (x1 + 12, cy - 1)], outline=color, fill=None)
        draw.line((cx, y1 + 22, cx, y2 - 22), fill=color, width=4)
        draw.line((x1 + 31, cy - 1, x2 - 31, cy - 1), fill=color, width=4)


def pill(draw, xy, title, body, accent, icon_kind=None):
    x1, y1, x2, y2 = xy
    rough_round_rect(draw, xy, 24, "#ffffff", accent, width=4)
    if icon_kind:
        draw.ellipse((x1 + 18, y1 + 22, x1 + 86, y1 + 90), fill="#fff8dc", outline=accent, width=3)
        simple_icon(draw, icon_kind, (x1 + 28, y1 + 30, x1 + 76, y1 + 78), accent)
        tx = x1 + 102
    else:
        tx = x1 + 24
    draw_wrapped(draw, (tx, y1 + 18, x2 - 16, y1 + 58), title, 29, bold=True, fill="#1c3340", min_size=20)
    draw_wrapped(draw, (tx, y1 + 60, x2 - 16, y2 - 12), body, 19, fill="#49606a", min_size=13)


def mini_chip(draw, xy, text, accent, fill="#ffffff"):
    rough_round_rect(draw, xy, 14, fill, accent, width=2, jitter=1)
    draw_wrapped(draw, (xy[0] + 8, xy[1] + 4, xy[2] - 8, xy[3] - 4), text, 15, fill="#34535f", align="center", valign="middle", min_size=11)


def document_icon(draw, x, y, color):
    draw.rounded_rectangle((x, y, x + 36, y + 46), radius=5, fill="#f7fbff", outline=color, width=3)
    draw.line((x + 9, y + 14, x + 27, y + 14), fill=color, width=3)
    draw.line((x + 9, y + 25, x + 27, y + 25), fill=color, width=3)
    draw.line((x + 9, y + 36, x + 23, y + 36), fill=color, width=3)


def perspective_layer(draw, xy, label, note, accent, items):
    x1, y1, x2, y2 = xy
    poly = [(x1 + 70, y1), (x2, y1 + 5), (x2 - 70, y2), (x1, y2 - 4)]
    draw.polygon(poly, fill="#fbfff6", outline=accent)
    rough_line(draw, poly + [poly[0]], accent, width=3, jitter=1, passes=1)
    draw_wrapped(draw, (x1 - 92, y1 + 8, x1 + 58, y2 + 4), label, 18, bold=True, fill="#162d38", align="right", valign="middle", min_size=13)
    if note:
        mini_chip(draw, (x2 - 142, y1 - 23, x2 + 8, y1 + 4), note, accent, "#f7fff1")
    usable_w = x2 - x1 - 170
    gap = usable_w / max(1, len(items) - 1)
    for idx, item in enumerate(items):
        cx = x1 + 120 + idx * gap
        cy = (y1 + y2) / 2 + (idx % 2) * 4 - 2
        if item in {"入账事件", "扣减事件", "回滚事件", "订单快照"}:
            document_icon(draw, cx - 18, cy - 26, accent)
        else:
            draw.ellipse((cx - 10, cy - 10, cx + 10, cy + 10), fill="#f8e6ba", outline=accent, width=2)
        draw_wrapped(draw, (cx - 50, cy + 24, cx + 50, cy + 48), item, 14, fill="#273f49", align="center", min_size=10)


def main():
    random.seed(3)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGB", (W, H), "#fffdf4")
    draw = ImageDraw.Draw(img)

    # Paper texture dots
    rng = random.Random(11)
    for _ in range(5200):
        x, y = rng.randrange(W), rng.randrange(H)
        c = rng.choice(["#f7efd8", "#f2f6ec", "#eef5fb", "#fff6df"])
        draw.point((x, y), fill=c)

    # Outer hand-drawn border
    rough_round_rect(draw, (18, 18, W - 18, H - 18), 44, None, "#2b7bd8", width=6, jitter=3)

    # Title brush
    for i in range(12):
        y = 34 + i * 5
        rough_line(draw, [(450, y), (1360, y + rng.uniform(-4, 4))], "#dcefcf", width=18, jitter=4, passes=1)
    centered(draw, (310, 36, 1490, 128), "讯飞学易积分经济模型", F_TITLE, fill="#0d3642")
    centered(draw, (420, 126, 1380, 166), "积分作为 AI 能力调用的统一计量单元：先入账、再扣减、全链路可追踪", F_BODY, fill="#31515d")

    # Left: points input
    rough_round_rect(draw, (70, 250, 390, 765), 30, "#fef7df", "#2e7cc3", width=4)
    coin(draw, 105, 250, 24, "1")
    draw_wrapped(draw, (135, 232, 375, 282), "积分来源与账户入账", 29, bold=True, fill="#152e3a", min_size=22)
    pill(draw, (108, 312, 355, 414), "套餐购买", "学校/机构开通积分包", "#38a175", "course")
    pill(draw, (108, 445, 355, 547), "活动赠送", "试用、运营活动补贴", "#d68a2f", "ppt")
    pill(draw, (108, 578, 355, 680), "后台发放", "管理员调整与补录", "#7b61c9", "verify")
    arrow(draw, (390, 505), (605, 505), "#145da0", width=8)

    # Center wallet
    rough_round_rect(draw, (610, 270, 1000, 720), 54, "#f2f8ff", "#226bc3", width=5)
    coin(draw, 805, 390, 94, "积分")
    draw_wrapped(draw, (660, 505, 950, 552), "积分账户", 36, bold=True, kai=True, fill="#0f3647", align="center", min_size=26)
    centered(draw, (650, 558, 960, 620), "统一余额池 / 用户可用额度", F_BODY, fill="#395763")
    for idx, txt in enumerate(["余额校验", "预扣减", "失败回滚", "成功落流水"]):
        x = 647 + idx * 82
        draw.rounded_rectangle((x, 642, x + 72, 681), radius=18, fill="#e7f2ff", outline="#8ab8e8", width=2)
        centered(draw, (x, 642, x + 72, 681), txt, F_TINY, fill="#1e4760")

    # Top governance bubble
    rough_round_rect(draw, (608, 178, 1005, 240), 31, "#efe7ff", "#7b61c9", width=4)
    centered(draw, (628, 184, 985, 236), "积分规则中心：按 bizType 配置单次消耗", F_BODY, fill="#382c68")
    arrow(draw, (805, 240), (805, 300), "#7b61c9", width=5, dashed=True)

    # Right service cards
    rough_round_rect(draw, (1090, 225, 1690, 800), 36, "#fff8ef", "#d4772c", width=5)
    coin(draw, 1125, 225, 26, "2")
    draw_wrapped(draw, (1160, 198, 1658, 244), "AI 能力消耗价目表", 29, bold=True, fill="#1c3340", min_size=22)

    services = [
        ("AI 对话", "CHAT", 2, "chat", "#2b7bd8"),
        ("内容验证", "VERIFY", 3, "verify", "#8a62c2"),
        ("思维导图生成", "MINDMAP", 5, "mind", "#35a371"),
        ("考试题生成", "EXAM", 5, "exam", "#d28725"),
        ("课程生成", "COURSE", 10, "course", "#2596be"),
        ("PPT 生成", "PPT", 10, "ppt", "#c94f5b"),
    ]
    card_w, card_h = 255, 145
    for i, (name, biz, pts, kind, color) in enumerate(services):
        col = i % 2
        row = i // 2
        x = 1132 + col * 285
        y = 275 + row * 164
        rough_round_rect(draw, (x, y, x + card_w, y + card_h), 26, "#ffffff", color, width=4)
        draw.ellipse((x + 18, y + 20, x + 80, y + 82), fill="#fff8dc", outline=color, width=3)
        simple_icon(draw, kind, (x + 26, y + 28, x + 72, y + 74), color)
        draw_wrapped(draw, (x + 94, y + 17, x + 238, y + 67), name, 29, bold=True, fill="#173240", min_size=18)
        draw_wrapped(draw, (x + 94, y + 64, x + 238, y + 88), biz, 19, fill="#5a6670", min_size=13)
        coin(draw, x + 195, y + 105, 26, f"-{pts}")
        draw_wrapped(draw, (x + 94, y + 94, x + 165, y + 123), "消耗积分", 19, fill="#6b5634", min_size=13)

    arrow(draw, (1000, 505), (1090, 505), "#145da0", width=8)

    # Middle detail layer inspired by the reference: raw events settle before feedback.
    perspective_layer(
        draw,
        (565, 758, 1065, 826),
        "明细沉淀",
        "",
        "#6fa75f",
        ["入账事件", "扣减事件", "回滚事件", "订单快照"],
    )
    mini_chip(draw, (604, 730, 720, 756), "userId", "#6fa75f", "#f7fff1")
    mini_chip(draw, (735, 730, 854, 756), "bizType", "#6fa75f", "#f7fff1")
    mini_chip(draw, (870, 730, 1010, 756), "requestId", "#6fa75f", "#f7fff1")
    arrow(draw, (805, 720), (805, 758), "#6fa75f", width=5, dashed=True)
    arrow(draw, (1395, 800), (1065, 792), "#6fa75f", width=4, dashed=True, curve=-40)

    # Bottom: ledger and feedback
    rough_round_rect(draw, (245, 835, 1580, 1020), 38, "#eef9e9", "#58a53a", width=5)
    coin(draw, 300, 858, 25, "3")
    draw_wrapped(draw, (360, 840, 950, 890), "扣减结果进入流水与经营反馈", 29, bold=True, fill="#183442", min_size=22)
    bottom_items = [
        ("扣减校验", "余额、权限、bizType 与幂等控制", "#2b7bd8"),
        ("积分流水", "记录用户、操作、消耗、时间、订单号", "#38a175"),
        ("可视化统计", "识别高频能力与积分消耗结构", "#d28725"),
        ("套餐优化", "按使用热度调整赠送、定价和限额", "#8a62c2"),
    ]
    for i, (title, body, color) in enumerate(bottom_items):
        x = 300 + i * 310
        rough_round_rect(draw, (x, 915, x + 265, 993), 22, "#ffffff", color, width=3)
        draw_wrapped(draw, (x + 18, 922, x + 248, 960), title, 27, bold=True, fill="#173240", min_size=18)
        draw_wrapped(draw, (x + 18, 960, x + 248, 988), body, 16, fill="#4a606c", min_size=11)

    arrow(draw, (1385, 800), (1385, 915), "#58a53a", width=6)
    arrow(draw, (440, 925), (610, 620), "#58a53a", width=5, dashed=True, curve=70)
    draw_wrapped(draw, (412, 780, 545, 810), "经营策略反哺", 19, fill="#44793b", min_size=13)

    # Small user character
    draw.ellipse((125, 735, 205, 815), fill="#ffd9bb", outline="#30343b", width=4)
    draw.arc((110, 709, 220, 789), 180, 360, fill="#30343b", width=18)
    draw.ellipse((145, 768, 151, 774), fill="#30343b")
    draw.ellipse((178, 768, 184, 774), fill="#30343b")
    draw.arc((154, 779, 180, 797), 10, 170, fill="#30343b", width=3)
    draw.rounded_rectangle((118, 811, 214, 897), radius=22, fill="#63c3a3", outline="#30343b", width=4)
    draw.rounded_rectangle((210, 791, 327, 866), radius=8, fill="#e8eef5", outline="#30343b", width=4)
    draw_wrapped(draw, (58, 914, 260, 972), "用户发起 AI 能力调用", 24, fill="#193441", align="center", min_size=15)
    arrow(draw, (255, 880), (620, 700), "#93b5d6", width=4, dashed=True, curve=-90)

    # Footer note
    rough_round_rect(draw, (1055, 1034, 1692, 1092), 18, "#ffffff", "#e0b34a", width=3)
    draw_wrapped(
        draw,
        (1075, 1040, 1672, 1086),
        "关键口径：按 bizType 固定扣减，生成类能力消耗更高，轻量交互与校验消耗更低。",
        17,
        fill="#34535f",
        align="center",
        valign="middle",
        min_size=12,
    )

    img.save(OUT, quality=95)
    print(OUT)


if __name__ == "__main__":
    main()
