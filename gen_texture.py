#!/usr/bin/env python3
"""生成 MengerAE2 的 16x16 方块贴图。

风格参照 AE2 / ExtendedAE 的接口方块：
- 1px 白色外框（带轻微阴影）
- 1px 彩色描边环（紫色，ME 主题；EAE 用这种彩色环区分接口类型）
- 1px 白色内框
- 10x10 浅色面板：3x3 门格海绵分形（2px 格 + 1px 浅色缝隙），中心为紫色无限核心
"""
import struct
import zlib

F2 = (242, 242, 242)   # 白
E8 = (232, 232, 234)   # 白阴影
FRAME_DARK = (107, 74, 163)   # 紫深
FRAME_HI = (149, 112, 208)    # 紫亮
A = (46, 127, 132)     # 青深（角格 / 描边）
B = (155, 232, 228)    # 青浅（面板底 / 缝隙）
C = (92, 194, 196)     # 青中（边格）
D = (176, 123, 232)    # 紫（核心）

px = [[F2 for _ in range(16)] for _ in range(16)]


def base_frame():
    # 外框：白边 + 轻微右下阴影
    for x in range(16):
        px[15][x] = E8 if x in (3, 4, 5, 6, 8, 9, 10, 11, 13, 14) else F2
        px[0][x] = F2
    px[0][7] = E8
    for y in range(16):
        px[y][15] = E8 if y in (1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14) else F2
        px[y][0] = F2
    px[3][0] = E8

    # 彩色描边环（距离 1）
    for x in range(1, 15):
        px[1][x] = FRAME_DARK
        px[14][x] = FRAME_HI
    for x in range(1, 4):
        px[1][x] = FRAME_DARK
    px[1][4] = FRAME_HI
    px[1][5] = FRAME_DARK
    for x in range(6, 15):
        px[1][x] = FRAME_HI
    for x in range(1, 4):
        px[14][x] = FRAME_DARK
    for x in range(4, 15):
        px[14][x] = FRAME_HI
    for y in range(2, 14):
        px[y][1] = FRAME_HI
        px[y][14] = FRAME_HI
    px[2][1] = FRAME_DARK
    px[13][1] = FRAME_DARK

    # 白色内框（距离 2）
    for x in range(2, 14):
        px[2][x] = F2
        px[13][x] = F2
    for y in range(2, 14):
        px[y][2] = F2
        px[y][13] = F2
    for x in (5, 8):
        px[2][x] = E8
    for x in (4, 5, 6, 9, 10):
        px[13][x] = E8
    px[2][2] = F2
    px[13][2] = F2


def panel():
    # 10x10 面板：3x3 门格（2px 格，1px 缝隙），中心紫色核心
    corner, edge = A, C

    def row(c, e):
        # c/e 是 RGB 元组，需转回字符键（A=深青角格，C=中青边格）
        ck = 'A' if c == A else 'C'
        ek = 'A' if e == A else 'C'
        # 1px 边距 + 2px 角 + 1px 缝 + 2px 边 + 1px 缝 + 2px 角 + 1px 边距 = 10
        return 'B' + ck * 2 + 'B' + ek * 2 + 'B' + ck * 2 + 'B'

    rows = [
        "B" * 10,
        row(corner, edge), row(corner, edge),
        "B" * 10,
        "B" + "CC" + "B" + "DD" + "B" + "CC" + "B",
        "B" + "CC" + "B" + "DD" + "B" + "CC" + "B",
        "B" * 10,
        row(corner, edge), row(corner, edge),
        "B" * 10,
    ]
    return rows


def chunk(tag: bytes, data: bytes) -> bytes:
    return (struct.pack(">I", len(data)) + tag + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF))


base_frame()
cmap = {'A': A, 'B': B, 'C': C, 'D': D}
for py in range(10):
    for q in range(10):
        px[3 + py][3 + q] = cmap[panel()[py][q]]

raw = b"".join(
    b"\x00" + b"".join(struct.pack("4B", *p, 255) for p in row)
    for row in px
)

png = (b"\x89PNG\r\n\x1a\n"
       + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
       + chunk(b"IDAT", zlib.compress(raw, 9))
       + chunk(b"IEND", b""))

out = "src/main/resources/assets/mengerae/textures/block/menger_port.png"
with open(out, "wb") as f:
    f.write(png)
print("wrote", out, len(png), "bytes")
