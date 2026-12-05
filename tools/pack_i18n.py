#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
pack.bin 词条追加工具（1.16.0）
--------------------------------------------------
为什么需要它：
  1.13.1 之后 52 个语言包被合并成单个 assets/i18n/pack.bin，仓库里不再有
  可直接编辑的 tsv 源文件，新增一条 UI 文案以前只能整体重建，风险极高。
  本脚本按 I18nManager.loadAsset 的读取格式做「原地追加」：
    - keys 段末尾加一行键名（新键序号 = 原键数）
    - 指定语言段末尾加 "序号\t值"
  未追加的语言段不需要管：I18nManager.get() 会按 当前语言 → en → zh → key 逐级兜底。

格式（小端，见 I18nManager 注释）：
  v1：uint32 段数；每段 uint8 codeLen + code + uint32 offset + uint32 length（offset 相对文件头）；
      段正文是「键序号\t转义后的值」逐行
  v2（1.22.3 起）：魔数 "WSI2" + uint32 段数；段索引同上；语言段正文改为「按行序隐含索引」，
      第 i 行即 keys 段第 i 行的键，与英文相同的译文行写一个 \x01 缺省标记（运行时回落 en）。
      v1 换 v2 省掉 52 份「序号+tab」前缀，并省掉重复英文译文。

用法：
  python3 tools/pack_i18n.py --dump
  python3 tools/pack_i18n.py --add-json words.json      # [{"key":..,"en":..,"zh":..}, ...]
  python3 tools/pack_i18n.py --add-key k --en "EN" --zh "中文"
"""
import argparse
import json
import struct
import sys
import os

PACK = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                    "app", "src", "main", "assets", "i18n", "pack.bin")


# ---------- v2 格式（1.22.3 体积瘦身） ----------
# v1 每个语言段每行都是「键序号\t值」，序号前缀在 52 种语言上共占 104 KB（12.4%）。
# v2 把段内改写成「按行序隐含索引」：第 i 行就是 keys 段第 i 行的键，不再写序号；
# 与英文（兜底语言）完全相同的译文行写一个 SEG_DEFAULT 标记，运行时回落到 en，行为等价。
# 头部多 4 字节魔数 "WSI2" 便于 I18nManager 与旧档区分（v1 头是 uint32 段数，首字节不会是 'W'）。
MAGIC = b"WSI2"
SEG_DEFAULT = "\x01"     # 该键本条语言无独立译文，回落 en
FMT = {"cur": 1}         # 最近一次 load 读到的格式；save 默认按它原样写回


def _v2_to_tsv(data):
    """v2 段正文 → 内存里的 v1 行格式（缺省行直接丢弃，缺条目由 get() 回落 en）。"""
    lines = data.decode("utf-8").split("\n")
    if lines and lines[-1] == "":
        lines.pop()
    out = []
    for i, ln in enumerate(lines):
        if ln == SEG_DEFAULT:
            continue
        out.append("%d\t%s" % (i, ln))
    return ("\n".join(out) + "\n").encode("utf-8") if out else b""


def _tsv_to_v2(data, nkeys):
    """内存里的 v1 行格式 → v2 段正文（严格 nkeys 行，缺的写缺省标记）。"""
    m = {}
    for ln in data.decode("utf-8").split("\n"):
        if not ln:
            continue
        t = ln.find("\t")
        if t <= 0:
            continue
        try:
            m[int(ln[:t])] = ln[t + 1:]
        except ValueError:
            continue
    return ("\n".join(m.get(i, SEG_DEFAULT) for i in range(nkeys)) + "\n").encode("utf-8")


def load(path):
    """解析 pack.bin（v1/v2 自动识别），返回段列表 [[code, bytes], ...]。

    语言段在内存里统一还原成 v1 行格式，这样 add_words / set_words 不必感知格式；
    save() 再按 FMT["cur"] 决定写回哪种格式。
    """
    raw = open(path, "rb").read()
    is_v2 = raw[:4] == MAGIC
    if is_v2:
        count = struct.unpack_from("<I", raw, 4)[0]
        pos = 8
    else:
        count = struct.unpack_from("<I", raw, 0)[0]
        pos = 4
    FMT["cur"] = 2 if is_v2 else 1
    segs = []
    for _ in range(count):
        clen = raw[pos]
        code = raw[pos + 1:pos + 1 + clen].decode("utf-8")
        off, ln = struct.unpack_from("<II", raw, pos + 1 + clen)
        body = raw[off:off + ln]
        if is_v2 and code != "keys":
            body = _v2_to_tsv(body)
        segs.append([code, body])
        pos += 1 + clen + 8
    return segs


def save(path, segs, fmt=None):
    """按段顺序重建文件并重算 offset；fmt=2 时语言段写成按行序隐含索引的紧凑格式。"""
    fmt = fmt or FMT["cur"]
    nkeys = len(key_lines(segs)) if fmt == 2 else 0
    bodies = []
    for code, data in segs:
        if fmt == 2 and code != "keys":
            bodies.append(_tsv_to_v2(data, nkeys))
        else:
            bodies.append(data)
    header_len = (8 if fmt == 2 else 4) + sum(1 + len(s[0].encode("utf-8")) + 8 for s in segs)
    body = b"".join(bodies)
    out = bytearray(header_len)
    if fmt == 2:
        out[0:4] = MAGIC
        struct.pack_into("<I", out, 4, len(segs))
    else:
        struct.pack_into("<I", out, 0, len(segs))
    pos = 8 if fmt == 2 else 4
    off = header_len
    for (code, _), data in zip(segs, bodies):
        cb = code.encode("utf-8")
        out[pos] = len(cb)
        out[pos + 1:pos + 1 + len(cb)] = cb
        struct.pack_into("<II", out, pos + 1 + len(cb), off, len(data))
        pos += 1 + len(cb) + 8
        off += len(data)
    with open(path, "wb") as f:
        f.write(bytes(out) + body)


def key_lines(segs):
    """返回 keys 段的行列表（去掉结尾空行）。"""
    for code, data in segs:
        if code == "keys":
            return data.decode("utf-8").rstrip("\n").split("\n")
    raise SystemExit("找不到 keys 段")


def seg(segs, code):
    for s in segs:
        if s[0] == code:
            return s
    return None


def add_words(segs, words):
    """追加词条。words: [{"key","en","zh"(可选)}]。已存在的键直接跳过。"""
    kl = key_lines(segs)
    existing = set(kl)
    added = []
    for w in words:
        k = w["key"]
        if k in existing:
            print("跳过已存在键:", k)
            continue
        idx = len(kl)
        kl.append(k)
        existing.add(k)
        # keys 段重写
        seg(segs, "keys")[1] = ("\n".join(kl) + "\n").encode("utf-8")
        # 英文段
        if w.get("en"):
            e = seg(segs, "en")
            if e is not None:
                e[1] = (e[1].decode("utf-8").rstrip("\n") + "\n%d\t%s\n" % (idx, w["en"])).encode("utf-8")
        # 中文段
        if w.get("zh"):
            z = seg(segs, "zh")
            if z is not None:
                z[1] = (z[1].decode("utf-8").rstrip("\n") + "\n%d\t%s\n" % (idx, w["zh"])).encode("utf-8")
        added.append(k)
    return added


def set_words(segs, words):
    """给（可能已存在的）键在指定语言段写入译文。

    words: [{"key": "...", "values": {"de": "...", "fr": "..."}}]
    与 add_words 的区别：add_words 只处理新键，且只认 en/zh；本函数可改任意语言段，
    已存在的键会被就地覆盖，用来补齐某一种语言的缺失词条。
    返回 [(语言代码, 键), ...]
    """
    kl = key_lines(segs)
    idx_of = {k: i for i, k in enumerate(kl)}
    changed = []
    for w in words:
        k = w["key"]
        if k not in idx_of:
            idx = len(kl)
            kl.append(k)
            idx_of[k] = idx
            seg(segs, "keys")[1] = ("\n".join(kl) + "\n").encode("utf-8")
            print("新增键:", k)
        idx = idx_of[k]
        for code, text in (w.get("values") or {}).items():
            s = seg(segs, code)
            if s is None:
                print("跳过（无此语言段）:", code)
                continue
            lines = [ln for ln in s[1].decode("utf-8").rstrip("\n").split("\n") if ln]
            hit = False
            for j, ln in enumerate(lines):
                if "\t" in ln and ln.split("\t", 1)[0] == str(idx):
                    lines[j] = "%d\t%s" % (idx, text)
                    hit = True
                    break
            if not hit:
                lines.append("%d\t%s" % (idx, text))
            s[1] = ("\n".join(lines) + "\n").encode("utf-8")
            changed.append((code, k))
    return changed


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dump", action="store_true")
    ap.add_argument("--add-json")
    ap.add_argument("--set-json")
    ap.add_argument("--add-key")
    ap.add_argument("--migrate-v2", action="store_true",
                    help="把 v1 档转换成 v2（去序号前缀 + 与英文相同的译文行写缺省标记）")
    ap.add_argument("--en", default="")
    ap.add_argument("--zh", default="")
    ap.add_argument("--pack", default=PACK)
    a = ap.parse_args()

    path = os.path.abspath(a.pack)
    segs = load(path)

    if a.dump:
        totals = sum(len(d) for _, d in segs)
        print("格式: v%d 段数: %d 文件: %d B" % (FMT["cur"], len(segs), os.path.getsize(path)))
        print("键数:", len(key_lines(segs)), "段合计:", totals, "B")
        for code, data in segs:
            print("  %-8s %7d B" % (code, len(data)))
        return

    if a.migrate_v2:
        before = os.path.getsize(path)
        en_map = {}
        for code, data in segs:
            if code == "en":
                for ln in data.decode("utf-8").split("\n"):
                    t = ln.find("\t")
                    if t > 0:
                        try:
                            en_map[int(ln[:t])] = ln[t + 1:]
                        except ValueError:
                            pass
        dropped = 0
        for s in segs:
            if s[0] in ("keys", "en"):
                continue          # en 是兜底语言，必须保持全量
            keep = []
            for ln in s[1].decode("utf-8").split("\n"):
                if not ln:
                    continue
                t = ln.find("\t")
                if t > 0:
                    try:
                        i = int(ln[:t])
                    except ValueError:
                        continue
                    if en_map.get(i) == ln[t + 1:]:
                        dropped += 1
                        continue
                keep.append(ln)
            s[1] = ("\n".join(keep) + "\n").encode("utf-8")
        save(path, segs, fmt=2)
        print("迁移完成: %d B → %d B（-%.1f%%），与英文相同而省略 %d 条"
              % (before, os.path.getsize(path), (before - os.path.getsize(path)) / before * 100, dropped))
        return

    if a.set_json:
        words = json.load(open(a.set_json, encoding="utf-8"))
        changed = set_words(segs, words)
        save(path, segs)
        langs = sorted({c for c, _ in changed})
        print("已写入 %d 条，涉及语言: %s" % (len(changed), ", ".join(langs)))
        print("新文件大小:", os.path.getsize(path), "B")
        return

    if a.add_json:
        words = json.load(open(a.add_json, encoding="utf-8"))
    elif a.add_key:
        words = [{"key": a.add_key, "en": a.en, "zh": a.zh}]
    else:
        ap.print_help()
        return

    added = add_words(segs, words)
    save(path, segs)
    print("已追加 %d 条: %s" % (len(added), ", ".join(added)))
    print("新文件大小:", os.path.getsize(path), "B")


if __name__ == "__main__":
    main()
