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
  uint32 段数
  每段：uint8 codeLen + code + uint32 offset + uint32 length   （offset 相对文件头）
  段正文：同语言词条按 "键序号\t转义后的值" 逐行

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


def load(path):
    """解析 pack.bin，返回 (段列表[(code, bytes)], 段数)。"""
    raw = open(path, "rb").read()
    count = struct.unpack_from("<I", raw, 0)[0]
    pos = 4
    segs = []
    for _ in range(count):
        clen = raw[pos]
        code = raw[pos + 1:pos + 1 + clen].decode("utf-8")
        off, ln = struct.unpack_from("<II", raw, pos + 1 + clen)
        segs.append([code, raw[off:off + ln]])
        pos += 1 + clen + 8
    return segs


def save(path, segs):
    """按原段顺序重建文件，重算每段 offset。"""
    header_len = 4 + sum(1 + len(s[0].encode("utf-8")) + 8 for s in segs)
    body = b"".join(s[1] for s in segs)
    out = bytearray(header_len)
    struct.pack_into("<I", out, 0, len(segs))
    pos = 4
    off = header_len
    for code, data in segs:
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
    ap.add_argument("--en", default="")
    ap.add_argument("--zh", default="")
    ap.add_argument("--pack", default=PACK)
    a = ap.parse_args()

    path = os.path.abspath(a.pack)
    segs = load(path)

    if a.dump:
        print("段数:", len(segs), "文件:", len(open(path, "rb").read()), "B")
        print("键数:", len(key_lines(segs)))
        for code, data in segs:
            print("  %-8s %7d B" % (code, len(data)))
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
