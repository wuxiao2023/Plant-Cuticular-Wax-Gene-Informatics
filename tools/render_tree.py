# -*- coding: utf-8 -*-
"""
render_tree.py - 系统发育树可视化
v5(2026-10-30, 客户反馈#5/#7):
  1) 本脚本固定随包放在 tools/ 下(不再放软件根目录);
  2) 新增「零依赖」纯 Python 渲染兜底: 环境里没有 ete3/matplotlib/PyQt5 时,
     自动改用内置 Newick 解析 + 径向布局 + 原生 PDF 绘制, 不再要求用户 pip 安装任何东西。
     有 ete3 时仍走原路径(视觉效果与旧版一致)。
v6.3(2026-11-02, 客户反馈):
  1) 树从圆周右侧开始画(原 arc_start=-180 从左侧起画, 展示是倒的);
  2) 叶名只显示一次(关闭 ete3 默认叶名, 修复查询基因名红黑重复);
  3) 删去节点前的 support 数字("1")与标题中的算法参数括号(括号在 Java 侧删除)。
用法(不变):
  python render_tree.py --tree X.ML.treefile --pdf out.pdf [--png out.png] \
         --queries A,B --title "..."
"""
import argparse
import math
import os
import struct
import sys
import zlib


def parse_args():
    p = argparse.ArgumentParser()
    p.add_argument("--tree", required=True, help="newick treefile")
    p.add_argument("--pdf", required=True, help="output pdf")
    p.add_argument("--png", default=None, help="optional png output")
    p.add_argument("--queries", default="", help="comma separated query accession names to highlight")
    p.add_argument("--title", default="", help="top title")
    p.add_argument("--size", type=int, default=640, help="image radius px")
    return p.parse_args()


# ─────────────────────────────────────────────────────────────
# 路径 A: ete3(若环境具备, 保持旧版视觉)
# ─────────────────────────────────────────────────────────────
def render_with_ete3(args, queries):
    from ete3 import Tree, faces, TextFace, NodeStyle, TreeStyle  # noqa
    t = Tree(args.tree)
    # v6.3(客户反馈 2026-11-02):
    #   1) 删去内部节点 support 红字(节点前的 "1");
    #   2) 每个叶节点统一用 TextFace 显示名字、关闭默认叶名(show_leaf_name=False),
    #      修复查询基因名出现两遍(红色高亮 + 默认黑色重复)的问题;
    #   3) arc_start 由 -180 改为 0: 树从圆周右侧开始画(原从左侧起画, 展示是倒的)。
    for node in t.traverse():
        if node.is_leaf():
            isq = node.name in queries
            lf = TextFace(node.name, fsize=12 if isq else 10, bold=isq)
            lf.fgcolor = "#CC0000" if isq else "#000000"
            node.add_face(lf, column=0, position="branch-right")
            st = NodeStyle()
            st["fgcolor"] = "#CC0000" if isq else "#000000"
            st["size"] = 8 if isq else 5
            node.set_style(st)
        else:
            # 隐藏 ete3 默认的内部节点蓝色圆点标记
            st = NodeStyle(); st["size"] = 0
            node.set_style(st)
    ts = TreeStyle()
    ts.mode = "c"; ts.arc_start = 0; ts.arc_span = 358; ts.show_scale = False
    ts.show_leaf_name = False
    if args.title:
        ts.title.add_face(TextFace(args.title, fsize=14, bold=True), column=0)
    base = os.path.dirname(os.path.abspath(args.pdf))
    os.makedirs(base, exist_ok=True)
    png_path = args.png or (os.path.splitext(args.pdf)[0] + ".png")
    try:
        t.render(png_path, tree_style=ts, w=args.size, h=args.size)
    except Exception:
        pass
    t.render(args.pdf, tree_style=ts, w=args.size, h=args.size)
    return os.path.exists(args.pdf) and os.path.getsize(args.pdf) > 0


# ─────────────────────────────────────────────────────────────
# 路径 B: 零依赖兜底(纯标准库: Newick 解析 + 径向布局 + 原生 PDF)
# ─────────────────────────────────────────────────────────────
class N:
    __slots__ = ('name', 'children', 'length', 'support', 'depth', 'angle', 'x', 'y', 'radius')
    def __init__(self):
        self.name = ''; self.children = []; self.length = 0.0
        self.support = None; self.depth = 0.0; self.angle = 0.0
        self.x = 0.0; self.y = 0.0


def parse_newick(s):
    """极简 Newick 解析器(支持带引号标签/内部节点支持值)。"""
    s = s.strip()
    if s.endswith(';'):
        s = s[:-1]
    pos = 0

    def parse_node():
        nonlocal pos
        node = N()
        if s[pos] == '(':
            pos += 1
            while True:
                node.children.append(parse_node())
                if s[pos] == ',':
                    pos += 1
                    continue
                if s[pos] == ')':
                    pos += 1
                    break
        # 标签 + 支持值
        start = pos
        while pos < len(s) and s[pos] not in '(),:;':
            pos += 1
        label = s[start:pos]
        if label.startswith("'"):
            node.name = label[1:-1].strip()
        else:
            node.name = label.strip()
        if pos < len(s) and s[pos] == ':':
            pos += 1
            ns = pos
            while pos < len(s) and s[pos] not in ',();':
                pos += 1
            try:
                node.length = float(s[ns:pos])
            except ValueError:
                node.length = 0.0
        if node.children and node.name.replace('.', '', 1).isdigit() and node.name:
            try:
                node.support = float(node.name)
                node.name = ''
            except ValueError:
                pass
        return node

    root = parse_node()
    return root


def layout(root, radius):
    """径向布局: 叶子均分圆周, 内部节点取子节点角度均值, 半径按分支长度累加。"""
    leaves = []

    def collect(n):
        if n.children:
            for c in n.children:
                collect(c)
        else:
            leaves.append(n)
    collect(root)

    nl = max(len(leaves), 1)
    # 归一化深度(0..1): 用从根出发的累加分支长度
    def setdepth(n, d):
        n.depth = d
        for c in n.children:
            setdepth(c, d + max(c.length, 0.0))
    setdepth(root, 0.0)
    maxd = max([l.depth for l in leaves] + [1e-9])
    # 无分支长度信息时退化为按层数
    if maxd <= 1e-9:
        def setlvl(n, lv):
            n.depth = lv
            for c in n.children:
                setlvl(c, lv + 1)
        setlvl(root, 0.0)
        maxd = max([l.depth for l in leaves] + [1.0])

    idx = [0]
    def assign(n):
        if not n.children:
            n.angle = 2 * math.pi * idx[0] / nl
            idx[0] += 1
        else:
            for c in n.children:
                assign(c)
            angs = [c.angle for c in n.children]
            n.angle = sum(angs) / len(angs)
        n.radius = radius * (0.12 + 0.88 * (n.depth / maxd))
    assign(root)

    def coords(n):
        n.x = n.radius * math.cos(n.angle)
        n.y = n.radius * math.sin(n.angle)
        for c in n.children:
            coords(c)
    coords(root)
    return leaves


def pdf_escape(s):
    return s.replace('\\', r'\\').replace('(', r'\(').replace(')', r'\)')


def write_pdf(path, root, leaves, queries, title, radius):
    """纯标准库生成 PDF(矢量线段 + Helvetica 文本)。"""
    W = H = int(radius * 2 + 220)
    cx = cy = W / 2.0
    ops = []

    def line(x1, y1, x2, y2, w=0.8, rgb=(0, 0, 0)):
        ops.append('%.3f %.3f %.3f RG %.2f w %.2f %.2f m %.2f %.2f l S'
                   % (rgb[0], rgb[1], rgb[2], w, cx + x1, cy + y1, cx + x2, cy + y2))

    def text(x, y, s, size=7, rgb=(0, 0, 0), bold=False):
        font = '/F2' if bold else '/F1'
        ops.append('BT %s %.1f Tf %.3f %.3f %.3f rg %.2f %.2f Td (%s) Tj ET'
                   % (font, size, rgb[0], rgb[1], rgb[2], cx + x, cy + y, pdf_escape(s)))

    if title:
        text(-radius, radius + 90, title, size=11, bold=True)

    RED = (0.8, 0.0, 0.0)

    def walk(n):
        for c in n.children:
            line(n.x, n.y, c.x, c.y)
            walk(c)
    walk(root)

    # v6.3(客户反馈): 删去内部节点 support 红字(节点前的 "1")

    # 叶标签
    for lf in leaves:
        nm = lf.name or '?'
        isq = nm in queries
        ext = 6
        tx = lf.x + (ext if lf.x >= 0 else -ext)
        ty = lf.y - 2
        text(tx, ty, nm, size=7 if not isq else 8, rgb=RED if isq else (0, 0, 0), bold=isq)
        if isq:
            ops.append('%.3f %.3f %.3f RG 1.2 w %.2f %.2f m %.2f %.2f l S'
                       % (RED[0], RED[1], RED[2], cx + lf.x - 3, cy + lf.y - 4, cx + lf.x + 3, cy + lf.y - 4))

    content = '\n'.join(ops).encode('latin-1', 'replace')
    objs = []
    objs.append(b'<< /Type /Catalog /Pages 2 0 R >>')
    objs.append(b'<< /Type /Pages /Kids [3 0 R] /Count 1 >>')
    objs.append(('<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %d %d] /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> /Contents 4 0 R >>' % (W, H)).encode())
    objs.append(b'<< /Length %d >>\nstream\n%s\nendstream' % (len(content), content))
    objs.append(b'<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>')
    objs.append(b'<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>')

    out = bytearray(b'%PDF-1.4\n')
    offsets = []
    for i, o in enumerate(objs, start=1):
        offsets.append(len(out))
        out += b'%d 0 obj\n' % i + o + b'\nendobj\n'
    xref = len(out)
    out += b'xref\n0 %d\n' % (len(objs) + 1)
    out += b'0000000000 65535 f \n'
    for off in offsets:
        out += b'%010d 00000 n \n' % off
    out += b'trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n' % (len(objs) + 1, xref)
    with open(path, 'wb') as f:
        f.write(bytes(out))
    return True


def render_fallback(args, queries):
    with open(args.tree, 'r', encoding='utf-8', errors='ignore') as f:
        newick = ''.join(f.readlines())
    root = parse_newick(newick)
    radius = max(int(args.size), 200)
    leaves = layout(root, radius)
    base = os.path.dirname(os.path.abspath(args.pdf))
    os.makedirs(base, exist_ok=True)
    ok = write_pdf(args.pdf, root, leaves, queries, args.title, radius)
    # 顺带产出同名 SVG(便于网页预览/二次编辑), 同样零依赖
    try:
        svg = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d"><rect width="100%%" height="100%%" fill="white"/>' % (radius * 2 + 220, radius * 2 + 220, radius * 2 + 220, radius * 2 + 220)]
        W = radius * 2 + 220
        c = W / 2.0
        def sl(n):
            for ch in n.children:
                sl2 = '<line x1="%.1f" y1="%.1f" x2="%.1f" y2="%.1f" stroke="black" stroke-width="0.8"/>' % (c + n.x, c - n.y, c + ch.x, c - ch.y)
                svg.append(sl2)
                sl(ch)
        sl(root)
        for lf in leaves:
            isq = (lf.name or '') in queries
            col = '#CC0000' if isq else '#000000'
            anchor = 'start' if lf.x >= 0 else 'end'
            svg.append('<text x="%.1f" y="%.1f" font-size="%d" fill="%s" font-family="Helvetica" text-anchor="%s">%s</text>'
                       % (c + lf.x + (6 if lf.x >= 0 else -6), c - lf.y, 11 if isq else 9, col, anchor, (lf.name or '?').replace('&', '&amp;')))
        svg.append('</svg>')
        with open(os.path.splitext(args.pdf)[0] + '.svg', 'w', encoding='utf-8') as f:
            f.write(''.join(svg))
    except Exception:
        pass
    return ok


def main():
    args = parse_args()
    queries = set(x.strip() for x in args.queries.split(',') if x.strip())
    if args.title:
        pass
    # 先试 ete3(视觉与旧版一致), 不可用则零依赖兜底
    try:
        if render_with_ete3(args, queries):
            return
        print('ete3 render produced no pdf, falling back to built-in renderer', file=sys.stderr)
    except Exception as e:
        print('ete3 unavailable (%s), using built-in zero-dependency renderer' % e.__class__.__name__, file=sys.stderr)
    try:
        if render_fallback(args, queries):
            return
    except Exception as e:
        print('fallback render failed: %s' % e, file=sys.stderr)
    sys.exit(1)


if __name__ == '__main__':
    main()
