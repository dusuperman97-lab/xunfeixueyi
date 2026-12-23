from __future__ import annotations

import re
from dataclasses import dataclass
from pathlib import Path
from typing import Iterable, List, Optional, Tuple

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Inches, Pt, RGBColor
from PIL import Image


ROOT = Path(
    r"D:\idea_workspace\xun-fei-xue-yi3\docs\latex\讯飞学弈智能学习平台_详细设计说明书_补充全部图片最终版"
)
OUT = ROOT / "main.docx"


@dataclass
class Element:
    kind: str
    value: object
    level: int = 0


def set_east_asia_font(run, font_name: str) -> None:
    run.font.name = font_name
    r_pr = run._element.get_or_add_rPr()
    r_fonts = r_pr.get_or_add_rFonts()
    r_fonts.set(qn("w:eastAsia"), font_name)


def read_source() -> str:
    main = (ROOT / "main.tex").read_text(encoding="utf-8")
    body: List[str] = []
    for line in main.splitlines():
        match = re.search(r"\\input\{([^}]+)\}", line)
        if match:
            rel = match.group(1)
            if rel.startswith("chapters/"):
                body.append((ROOT / f"{rel}.tex").read_text(encoding="utf-8"))
    return "\n".join(body)


def strip_comments(text: str) -> str:
    lines = []
    for line in text.splitlines():
        escaped = False
        cut = len(line)
        for i, ch in enumerate(line):
            if ch == "\\":
                escaped = not escaped
                continue
            if ch == "%" and not escaped:
                cut = i
                break
            escaped = False
        lines.append(line[:cut])
    return "\n".join(lines)


def find_matching_brace(text: str, start: int) -> int:
    depth = 0
    for i in range(start, len(text)):
        if text[i] == "{" and (i == 0 or text[i - 1] != "\\"):
            depth += 1
        elif text[i] == "}" and (i == 0 or text[i - 1] != "\\"):
            depth -= 1
            if depth == 0:
                return i
    return -1


def read_braced(text: str, command_start: int, command: str) -> Tuple[str, int]:
    brace = command_start + len(command)
    if brace >= len(text) or text[brace] != "{":
        return "", command_start + len(command)
    end = find_matching_brace(text, brace)
    if end == -1:
        return text[brace + 1 :], len(text)
    return text[brace + 1 : end], end + 1


def clean_plain(text: str) -> str:
    text = text.replace("\n", " ")
    text = re.sub(r"\\path\|([^|]+)\|", r"\1", text)
    text = re.sub(r"\\verb\|([^|]+)\|", r"\1", text)
    for cmd in ("textbf", "emph", "textit", "texttt"):
        pattern = re.compile(rf"\\{cmd}\{{([^{{}}]*)\}}")
        while pattern.search(text):
            text = pattern.sub(r"\1", text)
    replacements = {
        r"\_": "_",
        r"\%": "%",
        r"\&": "&",
        r"\#": "#",
        r"\{": "{",
        r"\}": "}",
        r"\textwidth": "",
        r"\textheight": "",
        r"\quad": " ",
        r"\ ": " ",
        "``": '"',
        "''": '"',
        "~": " ",
    }
    for src, dst in replacements.items():
        text = text.replace(src, dst)
    text = re.sub(r"\\[a-zA-Z]+\*?(?:\[[^\]]*\])?(?:\{([^{}]*)\})?", lambda m: m.group(1) or "", text)
    text = re.sub(r"\s+", " ", text)
    return text.strip()


def add_inline_runs(paragraph, text: str, bold: bool = False, italic: bool = False, mono: bool = False) -> None:
    i = 0
    buf: List[str] = []

    def flush() -> None:
        if not buf:
            return
        run = paragraph.add_run(clean_plain("".join(buf)))
        run.bold = bold
        run.italic = italic
        if mono:
            set_east_asia_font(run, "Consolas")
        buf.clear()

    while i < len(text):
        if text.startswith(r"\textbf{", i):
            flush()
            inner, nxt = read_braced(text, i, r"\textbf")
            add_inline_runs(paragraph, inner, True, italic, mono)
            i = nxt
        elif text.startswith(r"\emph{", i):
            flush()
            inner, nxt = read_braced(text, i, r"\emph")
            add_inline_runs(paragraph, inner, bold, True, mono)
            i = nxt
        elif text.startswith(r"\texttt{", i):
            flush()
            inner, nxt = read_braced(text, i, r"\texttt")
            add_inline_runs(paragraph, inner, bold, italic, True)
            i = nxt
        elif text.startswith(r"\path|", i) or text.startswith(r"\verb|", i):
            flush()
            end = text.find("|", i + 6)
            if end == -1:
                end = len(text)
            start = i + 6
            run = paragraph.add_run(text[start:end])
            set_east_asia_font(run, "Consolas")
            i = end + 1
        else:
            buf.append(text[i])
            i += 1
    flush()


def extract_environment(text: str, pos: int, name: str) -> Tuple[str, int]:
    begin = re.search(rf"\\begin\{{{name}\}}(?:\{{[^}}]*\}})?", text[pos:])
    if not begin:
        return "", pos
    start = pos + begin.end()
    end_pat = rf"\\end\{{{name}\}}"
    end = re.search(end_pat, text[start:])
    if not end:
        return text[start:], len(text)
    return text[start : start + end.start()], start + end.end()


def split_items(block: str) -> List[str]:
    parts = re.split(r"(?<!\\)\\item\b", block)
    return [clean_plain(p) for p in parts[1:] if clean_plain(p)]


def split_latex_rows(block: str) -> List[str]:
    rows: List[str] = []
    current: List[str] = []
    i = 0
    while i < len(block):
        if block.startswith(r"\\", i):
            row = "".join(current).strip()
            if row:
                rows.append(row)
            current = []
            i += 2
        else:
            current.append(block[i])
            i += 1
    tail = "".join(current).strip()
    if tail:
        rows.append(tail)
    return rows


def split_cells(row: str) -> List[str]:
    cells: List[str] = []
    current: List[str] = []
    depth = 0
    i = 0
    while i < len(row):
        ch = row[i]
        if ch == "{" and (i == 0 or row[i - 1] != "\\"):
            depth += 1
        elif ch == "}" and (i == 0 or row[i - 1] != "\\"):
            depth -= 1
        if ch == "&" and depth == 0 and (i == 0 or row[i - 1] != "\\"):
            cells.append(clean_plain("".join(current)))
            current = []
        else:
            current.append(ch)
        i += 1
    cells.append(clean_plain("".join(current)))
    return cells


def parse_table(block: str) -> List[List[str]]:
    block = re.sub(r"\\rowcolor\{[^}]+\}", "", block)
    block = re.sub(r"\\rowcolors\{[^}]+\}\{[^}]+\}\{[^}]+\}", "", block)
    block = re.sub(r"\\(hline|toprule|midrule|bottomrule|endfirsthead|endhead|endfoot|endlastfoot)", r"\\\\", block)
    rows = []
    seen = set()
    for row in split_latex_rows(block):
        row = row.strip()
        if not row or row.startswith(r"\caption"):
            continue
        cells = [c for c in split_cells(row) if c != ""]
        if len(cells) >= 2:
            key = tuple(cells)
            if key not in seen:
                rows.append(cells)
                seen.add(key)
    return rows


def parse_elements(text: str) -> List[Element]:
    text = strip_comments(text)
    elements: List[Element] = []
    paragraph: List[str] = []
    pos = 0

    token_re = re.compile(
        r"\\(chapter|section|subsection|subsubsection)\{"
        r"|\\begin\{(figure|itemize|enumerate|longtable)\}"
        r"|\\includegraphics(?:\[[^\]]*\])?\{([^}]+)\}"
        r"|\\noindent\\rule\{[^}]+\}\{[^}]+\}"
    )

    def flush_paragraph() -> None:
        text_value = clean_plain(" ".join(paragraph))
        paragraph.clear()
        if text_value:
            elements.append(Element("paragraph", text_value))

    while pos < len(text):
        match = token_re.search(text, pos)
        chunk = text[pos : match.start() if match else len(text)]
        for part in re.split(r"\n\s*\n", chunk):
            if part.strip():
                paragraph.append(part.strip())
                flush_paragraph()
        if not match:
            break

        flush_paragraph()
        if match.group(1):
            command = match.group(1)
            brace = match.end() - 1
            end = find_matching_brace(text, brace)
            title = clean_plain(text[brace + 1 : end])
            level = {"chapter": 1, "section": 2, "subsection": 3, "subsubsection": 4}[command]
            elements.append(Element("heading", title, level))
            pos = end + 1
        elif match.group(2) in {"itemize", "enumerate"}:
            env = match.group(2)
            block, pos = extract_environment(text, match.start(), env)
            elements.append(Element(env, split_items(block)))
        elif match.group(2) == "longtable":
            block, pos = extract_environment(text, match.start(), "longtable")
            rows = parse_table(block)
            if rows:
                elements.append(Element("table", rows))
        elif match.group(2) == "figure":
            block, pos = extract_environment(text, match.start(), "figure")
            img = re.search(r"\\includegraphics(?:\[[^\]]*\])?\{([^}]+)\}", block)
            if img:
                elements.append(Element("image", img.group(1)))
        elif match.group(3):
            elements.append(Element("image", match.group(3)))
            pos = match.end()
        else:
            elements.append(Element("rule", ""))
            pos = match.end()
    return elements


def set_cell_shading(cell, fill: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill)
    tc_pr.append(shd)


def set_cell_text(cell, text: str, bold: bool = False, color: Optional[RGBColor] = None) -> None:
    cell.text = ""
    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER if len(text) < 18 else WD_ALIGN_PARAGRAPH.LEFT
    run = p.add_run(text)
    run.bold = bold
    if color:
        run.font.color.rgb = color
    run.font.size = Pt(9)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def set_repeat_table_header(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def configure_styles(doc: Document) -> None:
    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Times New Roman"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "楷体")
    normal.font.size = Pt(11)
    normal.paragraph_format.first_line_indent = Cm(0.74)
    normal.paragraph_format.line_spacing = 1.15
    normal.paragraph_format.space_after = Pt(4)

    for name, size in [("Heading 1", 18), ("Heading 2", 15), ("Heading 3", 13), ("Heading 4", 11)]:
        style = styles[name]
        style.font.name = "Times New Roman"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")
        style.font.size = Pt(size)
        style.font.bold = True
        style.font.color.rgb = RGBColor(31, 78, 121)
        style.paragraph_format.space_before = Pt(12)
        style.paragraph_format.space_after = Pt(6)
        style.paragraph_format.first_line_indent = None


def add_header_footer(doc: Document) -> None:
    for section in doc.sections:
        header = section.header.paragraphs[0]
        header.alignment = WD_ALIGN_PARAGRAPH.CENTER
        header.text = "第十五届“中国软件杯”大学生软件设计大赛"
        for run in header.runs:
            run.font.size = Pt(9)
            set_east_asia_font(run, "宋体")

        footer = section.footer.paragraphs[0]
        footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
        fld = OxmlElement("w:fldSimple")
        fld.set(qn("w:instr"), "PAGE")
        footer._p.append(fld)


def add_cover(doc: Document) -> None:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(24)
    run = p.add_run("讯飞学弈  -  AI 智能学习平台")
    run.bold = True
    run.font.size = Pt(26)
    set_east_asia_font(run, "黑体")

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run("基于大小模型协同的 AI 学习辅助")
    run.bold = True
    run.font.size = Pt(20)
    set_east_asia_font(run, "黑体")

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(96)
    run = p.add_run("详\n细\n设\n计")
    run.bold = True
    run.font.size = Pt(34)
    set_east_asia_font(run, "黑体")

    for text in ("参赛团队：啊对对队", "成员：潘骧骏、杜勇超"):
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_before = Pt(12)
        run = p.add_run(text)
        run.bold = True
        run.font.size = Pt(12)
        set_east_asia_font(run, "黑体")

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    p.paragraph_format.space_before = Pt(60)
    run = p.add_run("2026 年 6 月 30 日")
    run.font.size = Pt(14)
    set_east_asia_font(run, "宋体")
    doc.add_page_break()


def number_headings(elements: Iterable[Element]) -> List[Tuple[int, str]]:
    counters = [0, 0, 0, 0]
    toc: List[Tuple[int, str]] = []
    for el in elements:
        if el.kind != "heading":
            continue
        level = el.level
        counters[level - 1] += 1
        for idx in range(level, 4):
            counters[idx] = 0
        number = ".".join(str(n) for n in counters[:level] if n)
        el.value = f"{number}. {el.value}" if level == 1 else f"{number} {el.value}"
        toc.append((level, str(el.value)))
    return toc


def add_toc(doc: Document, toc: List[Tuple[int, str]]) -> None:
    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = title.add_run("目录")
    run.bold = True
    run.font.size = Pt(18)
    set_east_asia_font(run, "黑体")

    for level, text in toc:
        p = doc.add_paragraph()
        p.paragraph_format.left_indent = Cm((level - 1) * 0.6)
        p.paragraph_format.first_line_indent = None
        run = p.add_run(text)
        run.font.size = Pt(10)
        set_east_asia_font(run, "宋体")
    doc.add_page_break()


def add_image(doc: Document, rel_path: str) -> None:
    path = ROOT / rel_path
    if not path.exists():
        return
    doc.add_paragraph()
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    max_width = Inches(6.0)
    max_height = Inches(7.2)
    with Image.open(path) as img:
        width, height = img.size
    ratio = min(max_width / width, max_height / height)
    p.add_run().add_picture(str(path), width=int(width * ratio), height=int(height * ratio))


def build_docx(elements: List[Element]) -> None:
    doc = Document()
    section = doc.sections[0]
    section.page_width = Cm(21)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.2)
    section.bottom_margin = Cm(2.2)
    section.left_margin = Cm(2.8)
    section.right_margin = Cm(2.8)
    configure_styles(doc)
    add_header_footer(doc)
    add_cover(doc)

    toc = number_headings(elements)
    add_toc(doc, toc)

    for el in elements:
        if el.kind == "heading":
            level = min(el.level, 4)
            p = doc.add_heading(str(el.value), level=level)
            p.paragraph_format.first_line_indent = None
        elif el.kind == "paragraph":
            p = doc.add_paragraph()
            add_inline_runs(p, str(el.value))
        elif el.kind == "itemize":
            for item in el.value:
                p = doc.add_paragraph(style="List Bullet")
                add_inline_runs(p, item)
        elif el.kind == "enumerate":
            for item in el.value:
                p = doc.add_paragraph(style="List Number")
                add_inline_runs(p, item)
        elif el.kind == "image":
            add_image(doc, str(el.value))
        elif el.kind == "table":
            rows = el.value
            cols = max(len(r) for r in rows)
            table = doc.add_table(rows=len(rows), cols=cols)
            table.style = "Table Grid"
            table.autofit = True
            for r_idx, row in enumerate(rows):
                if r_idx == 0:
                    set_repeat_table_header(table.rows[r_idx])
                for c_idx in range(cols):
                    cell = table.cell(r_idx, c_idx)
                    value = row[c_idx] if c_idx < len(row) else ""
                    set_cell_text(cell, value, bold=r_idx == 0, color=RGBColor(255, 255, 255) if r_idx == 0 else None)
                    if r_idx == 0:
                        set_cell_shading(cell, "4A76C5")
                    elif r_idx % 2 == 0:
                        set_cell_shading(cell, "E8EEF8")
            doc.add_paragraph()
        elif el.kind == "rule":
            doc.add_paragraph()

    doc.save(OUT)


def main() -> None:
    elements = parse_elements(read_source())
    build_docx(elements)
    print(f"wrote {OUT}")
    print(f"elements {len(elements)}")
    print(f"size {OUT.stat().st_size}")


if __name__ == "__main__":
    main()
