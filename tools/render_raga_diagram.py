from __future__ import annotations

import html
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "docs" / "delivery_work"
PNG_OUT = OUT_DIR / "raga_retrieval_framework_7stage.png"
SVG_OUT = OUT_DIR / "raga_retrieval_framework_7stage.svg"

W, H = 2560, 800
FONT_REG = Path("C:/Windows/Fonts/msyh.ttc")
FONT_BOLD = Path("C:/Windows/Fonts/msyhbd.ttc")


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONT_BOLD if bold else FONT_REG), size)


def blend(hex_color: str, alpha: int = 255) -> tuple[int, int, int, int]:
    hex_color = hex_color.lstrip("#")
    return (
        int(hex_color[0:2], 16),
        int(hex_color[2:4], 16),
        int(hex_color[4:6], 16),
        alpha,
    )


def scaled(value):
    if isinstance(value, tuple):
        return tuple(int(round(v * SCALE)) for v in value)
    return int(round(value * SCALE))


def text_size(draw: ImageDraw.ImageDraw, value: str, fnt: ImageFont.FreeTypeFont) -> tuple[int, int]:
    box = draw.textbbox((0, 0), value, font=fnt)
    return box[2] - box[0], box[3] - box[1]


def draw_centered(
    draw: ImageDraw.ImageDraw,
    xy: tuple[float, float],
    lines: list[tuple[str, ImageFont.FreeTypeFont, str]],
    line_gap: float = 12,
):
    total_h = 0
    sizes = []
    for value, fnt, _ in lines:
        width, height = text_size(draw, value, fnt)
        sizes.append((width, height))
        total_h += height
    total_h += line_gap * SCALE * (len(lines) - 1)
    y = xy[1] * SCALE - total_h / 2
    for (value, fnt, color), (width, height) in zip(lines, sizes):
        x = xy[0] * SCALE - width / 2
        draw.text((x, y), value, font=fnt, fill=blend(color))
        y += height + line_gap * SCALE


def rounded_box(
    draw: ImageDraw.ImageDraw,
    x: float,
    y: float,
    w: float,
    h: float,
    stroke: str,
    fill: str,
    radius: float = 12,
    width: float = 3,
):
    rect = [scaled(x), scaled(y), scaled(x + w), scaled(y + h)]
    shadow = [rect[0] + scaled(3), rect[1] + scaled(4), rect[2] + scaled(3), rect[3] + scaled(4)]
    draw.rounded_rectangle(shadow, radius=scaled(radius), fill=blend("#000000", 12))
    draw.rounded_rectangle(rect, radius=scaled(radius), fill=blend(fill), outline=blend(stroke), width=scaled(width))


def diamond(draw: ImageDraw.ImageDraw, cx: float, cy: float, w: float, h: float, stroke: str, fill: str):
    points = [
        scaled((cx, cy - h / 2)),
        scaled((cx + w / 2, cy)),
        scaled((cx, cy + h / 2)),
        scaled((cx - w / 2, cy)),
    ]
    shadow = [(x + scaled(4), y + scaled(6)) for x, y in points]
    draw.polygon(shadow, fill=blend("#000000", 18))
    draw.polygon(points, fill=blend(fill), outline=blend(stroke))
    draw.line(points + [points[0]], fill=blend(stroke), width=scaled(3), joint="curve")


def arrow_head(draw: ImageDraw.ImageDraw, start: tuple[float, float], end: tuple[float, float], color: str):
    sx, sy = start
    ex, ey = end
    angle = math.atan2(ey - sy, ex - sx)
    length = 20
    spread = math.radians(25)
    points = [(ex, ey)]
    for direction in (angle + math.pi - spread, angle + math.pi + spread):
        points.append((ex + length * math.cos(direction), ey + length * math.sin(direction)))
    draw.polygon([scaled(p) for p in points], fill=blend(color))


def arrow_line(
    draw: ImageDraw.ImageDraw,
    points: list[tuple[float, float]],
    color: str = "#111827",
    width: float = 4,
):
    draw.line([scaled(p) for p in points], fill=blend(color), width=scaled(width), joint="curve")
    arrow_head(draw, points[-2], points[-1], color)


def cubic_points(
    p0: tuple[float, float],
    p1: tuple[float, float],
    p2: tuple[float, float],
    p3: tuple[float, float],
    steps: int = 36,
) -> list[tuple[float, float]]:
    pts = []
    for i in range(steps + 1):
        t = i / steps
        x = (
            (1 - t) ** 3 * p0[0]
            + 3 * (1 - t) ** 2 * t * p1[0]
            + 3 * (1 - t) * t**2 * p2[0]
            + t**3 * p3[0]
        )
        y = (
            (1 - t) ** 3 * p0[1]
            + 3 * (1 - t) ** 2 * t * p1[1]
            + 3 * (1 - t) * t**2 * p2[1]
            + t**3 * p3[1]
        )
        pts.append((x, y))
    return pts


def draw_card(
    draw: ImageDraw.ImageDraw,
    x: float,
    y: float,
    w: float,
    h: float,
    stroke: str,
    fill: str,
    title: str,
    subtitle: str | None = None,
    title_color: str | None = None,
    title_size: int = 28,
):
    rounded_box(draw, x, y, w, h, stroke, fill)
    title_font = font(title_size * SCALE, bold=True)
    subtitle_font = font(20 * SCALE, bold=True)
    lines = [(title, title_font, title_color or stroke)]
    if subtitle:
        lines.append((subtitle, subtitle_font, "#111827"))
    draw_centered(draw, (x + w / 2, y + h / 2), lines, line_gap=16)


def render_png():
    img = Image.new("RGBA", (W * SCALE, H * SCALE), blend("#FFFFFF"))
    draw = ImageDraw.Draw(img)

    title_font = font(58 * SCALE, bold=True)
    draw_centered(draw, (W / 2, 73), [("七阶段 RAGA 检索框架图", title_font, "#050505")])

    y = 345
    h = 150
    start = (40, 365, 190, 110)
    s1 = (300, y, 240, h)
    d = (690, 420, 190, 190)
    hyde = (820, 170, 330, 130)
    direct = (845, 590, 150, 55)
    s3 = (1000, y, 300, h)
    s4 = (1345, y, 220, h)
    s5 = (1610, y, 220, h)
    s6 = (1875, y, 220, h)
    s7 = (2140, y, 220, h)
    end = (2390, 365, 140, 110)

    draw_card(draw, *start, "#2563EB", "#F8FBFF", "用户原始查询", None, "#111827", 25)
    draw_card(draw, *s1, "#2563EB", "#F7FAFF", "① 查询改写", "语义消歧 · 关键词扩展", "#2563EB")
    diamond(draw, d[0], d[1], d[2], d[3], "#7C3AED", "#FCF7FF")
    draw_centered(
        draw,
        (d[0], d[1]),
        [("是否启用", font(27 * SCALE, bold=True), "#111827"), ("HyDE？", font(27 * SCALE, bold=True), "#111827")],
        line_gap=10,
    )
    draw_card(draw, *hyde, "#8A8A8A", "#FAFAFA", "② HyDE 假设文档生成", "假设答案增强召回（可选）", "#111827")
    draw_card(draw, *direct, "#8A8A8A", "#FFFFFF", "直接检索", None, "#111827", 23)
    draw_card(draw, *s3, "#16A34A", "#F4FFF7", "③ 向量检索", "Dense Embedding 语义召回", "#16A34A")
    draw_card(draw, *s4, "#F97316", "#FFF9F3", "④ 权限过滤", "租户 · 角色 · 资源权限", "#F97316")
    draw_card(draw, *s5, "#DB2777", "#FFF5FA", "⑤ 重排序", "Cross-Encoder Reranking", "#DB2777")
    draw_card(draw, *s6, "#0891B2", "#F2FDFF", "⑥ 引用生成", "来源绑定 · 证据定位", "#0891B2")
    draw_card(draw, *s7, "#0D9488", "#F1FFFC", "⑦ 上下文格式化", "内容拼接 · 引用注入", "#0D9488", 26)
    draw_card(draw, *end, "#0F766E", "#F0FDFA", "返回", "RAGA 上下文", "#111827", 25)

    arrow_line(draw, [(start[0] + start[2], 420), (s1[0], 420)])
    arrow_line(draw, [(s1[0] + s1[2], 420), (d[0] - d[2] / 2, 420)])
    arrow_line(draw, [(d[0] + d[2] / 2, 420), (s3[0], 420)])
    arrow_line(draw, [(s3[0] + s3[2], 420), (s4[0], 420)])
    arrow_line(draw, [(s4[0] + s4[2], 420), (s5[0], 420)])
    arrow_line(draw, [(s5[0] + s5[2], 420), (s6[0], 420)])
    arrow_line(draw, [(s6[0] + s6[2], 420), (s7[0], 420)])
    arrow_line(draw, [(s7[0] + s7[2], 420), (end[0], 420)])

    y_curve = cubic_points((690, 325), (690, 235), (735, 235), (820, 235))
    arrow_line(draw, y_curve)
    draw.text(scaled((608, 244)), "Y", font=font(26 * SCALE, bold=True), fill=blend("#111827"))

    hyde_to_s3 = cubic_points((1150, 235), (1220, 235), (1165, 330), (1135, 345), steps=24)
    arrow_line(draw, hyde_to_s3)

    n_curve = cubic_points((690, 515), (690, 590), (760, 618), (845, 618))
    arrow_line(draw, n_curve)
    draw.text(scaled((608, 574)), "N", font=font(26 * SCALE, bold=True), fill=blend("#111827"))
    direct_to_s3 = cubic_points((995, 618), (1110, 618), (1110, 520), (1135, 495), steps=30)
    arrow_line(draw, direct_to_s3)

    img = img.resize((W, H), Image.Resampling.LANCZOS)
    PNG_OUT.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(PNG_OUT, quality=96)


def svg_text(x: float, y: float, value: str, size: int, color: str, weight: int = 700, anchor: str = "middle"):
    return (
        f'<text x="{x}" y="{y}" text-anchor="{anchor}" '
        f'font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="{size}" '
        f'font-weight="{weight}" fill="{color}">{html.escape(value)}</text>'
    )


def svg_card(x, y, w, h, stroke, fill, title, subtitle=None, title_color=None, title_size=28):
    title_y = y + h / 2 - (12 if subtitle else -9)
    parts = [
        f'<rect x="{x + 3}" y="{y + 4}" width="{w}" height="{h}" rx="12" fill="#000" opacity="0.05"/>',
        f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="12" fill="{fill}" stroke="{stroke}" stroke-width="3"/>',
        svg_text(x + w / 2, title_y, title, title_size, title_color or stroke, 700),
    ]
    if subtitle:
        parts.append(svg_text(x + w / 2, y + h / 2 + 35, subtitle, 20, "#111827", 700))
    return "\n".join(parts)


def arrow_marker():
    return """
<defs>
  <marker id="arrow" markerWidth="13" markerHeight="13" refX="11" refY="6.5" orient="auto">
    <path d="M1,1 L12,6.5 L1,12 Z" fill="#111827"/>
  </marker>
</defs>
"""


def path(points: list[tuple[float, float]]):
    d = f"M {points[0][0]} {points[0][1]}"
    for point in points[1:]:
        d += f" L {point[0]} {point[1]}"
    return f'<path d="{d}" fill="none" stroke="#111827" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" marker-end="url(#arrow)"/>'


def cubic(p0, p1, p2, p3):
    return (
        f'<path d="M {p0[0]} {p0[1]} C {p1[0]} {p1[1]}, {p2[0]} {p2[1]}, {p3[0]} {p3[1]}" '
        f'fill="none" stroke="#111827" stroke-width="4" stroke-linecap="round" marker-end="url(#arrow)"/>'
    )


def render_svg():
    y = 345
    h = 150
    start = (40, 365, 190, 110)
    s1 = (300, y, 240, h)
    hyde = (820, 170, 330, 130)
    direct = (845, 590, 150, 55)
    s3 = (1000, y, 300, h)
    s4 = (1345, y, 220, h)
    s5 = (1610, y, 220, h)
    s6 = (1875, y, 220, h)
    s7 = (2140, y, 220, h)
    end = (2390, 365, 140, 110)

    parts = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">',
        arrow_marker(),
        '<rect width="100%" height="100%" fill="#FFFFFF"/>',
        svg_text(W / 2, 92, "七阶段 RAGA 检索框架图", 58, "#050505", 800),
        svg_card(*start, "#2563EB", "#F8FBFF", "用户原始查询", None, "#111827", 25),
        svg_card(*s1, "#2563EB", "#F7FAFF", "① 查询改写", "语义消歧 · 关键词扩展", "#2563EB"),
        '<polygon points="690,325 785,420 690,515 595,420" fill="#FCF7FF" stroke="#7C3AED" stroke-width="3"/>',
        svg_text(690, 412, "是否启用", 27, "#111827", 700),
        svg_text(690, 452, "HyDE？", 27, "#111827", 700),
        svg_card(*hyde, "#8A8A8A", "#FAFAFA", "② HyDE 假设文档生成", "假设答案增强召回（可选）", "#111827"),
        svg_card(*direct, "#8A8A8A", "#FFFFFF", "直接检索", None, "#111827", 23),
        svg_card(*s3, "#16A34A", "#F4FFF7", "③ 向量检索", "Dense Embedding 语义召回", "#16A34A"),
        svg_card(*s4, "#F97316", "#FFF9F3", "④ 权限过滤", "租户 · 角色 · 资源权限", "#F97316"),
        svg_card(*s5, "#DB2777", "#FFF5FA", "⑤ 重排序", "Cross-Encoder Reranking", "#DB2777"),
        svg_card(*s6, "#0891B2", "#F2FDFF", "⑥ 引用生成", "来源绑定 · 证据定位", "#0891B2"),
        svg_card(*s7, "#0D9488", "#F1FFFC", "⑦ 上下文格式化", "内容拼接 · 引用注入", "#0D9488", 26),
        svg_card(*end, "#0F766E", "#F0FDFA", "返回", "RAGA 上下文", "#111827", 25),
        path([(230, 420), (300, 420)]),
        path([(540, 420), (595, 420)]),
        path([(785, 420), (1000, 420)]),
        path([(1300, 420), (1345, 420)]),
        path([(1565, 420), (1610, 420)]),
        path([(1830, 420), (1875, 420)]),
        path([(2095, 420), (2140, 420)]),
        path([(2360, 420), (2390, 420)]),
        cubic((690, 325), (690, 235), (735, 235), (820, 235)),
        svg_text(615, 265, "Y", 26, "#111827", 800),
        cubic((1150, 235), (1220, 235), (1165, 330), (1135, 345)),
        cubic((690, 515), (690, 590), (760, 618), (845, 618)),
        svg_text(615, 595, "N", 26, "#111827", 800),
        cubic((995, 618), (1110, 618), (1110, 520), (1135, 495)),
        "</svg>",
    ]
    SVG_OUT.parent.mkdir(parents=True, exist_ok=True)
    SVG_OUT.write_text("\n".join(parts), encoding="utf-8")


if __name__ == "__main__":
    SCALE = 2
    render_png()
    render_svg()
    print(PNG_OUT)
    print(SVG_OUT)
