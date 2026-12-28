#!/usr/bin/env python3
"""Generate structured GitHub Release notes (banner, APK checksum, changelog excerpt, install tips)."""

import hashlib
import os
import re
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
REPO_URL = "https://github.com/Chaniug/BingDaily"


def sha256_of(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def extract_changelog(version: str) -> str:
    changelog = REPO_ROOT / "CHANGELOG.md"
    if not changelog.exists():
        return "- 详见提交历史。"
    text = changelog.read_text(encoding="utf-8")
    pattern = re.compile(rf"^##\s+\[?{re.escape(version)}\]?(?:\s*-\s*[^\n]*)?\s*$", re.MULTILINE)
    m = pattern.search(text)
    if not m:
        return "- 详见下方完整提交记录与更新说明。"
    rest = text[m.end():]
    nxt = re.search(r"^##\s+", rest, re.MULTILINE)
    section = rest[: nxt.start()] if nxt else rest
    section = section.strip()
    return section if section else "- 常规维护与稳定性改进。"


def main() -> None:
    tag = os.environ.get("GITHUB_REF_NAME", "v1.1.0")
    version = tag[1:] if tag.startswith("v") else tag
    apk_name = f"BingDaily-{tag}.apk"
    apk_path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("dist") / apk_name
    out_path = Path(sys.argv[2]) if len(sys.argv) > 2 else Path("release_notes.md")

    digest = sha256_of(apk_path)
    size_mb = apk_path.stat().st_size / (1024 * 1024)
    highlights = extract_changelog(version)
    banner_url = f"https://raw.githubusercontent.com/Chaniug/BingDaily/{tag}/docs/banner.png"

    body = f"""<p align="center">
  <img src="{banner_url}" alt="BingDaily Banner" width="760" />
</p>

每天一张必应官方原生竖屏精选壁纸。默认只换桌面不破坏锁屏，平时零后台轮询、无广告无统计。

## ⬇️ 下载与校验

| 文件 | 大小 | SHA-256 |
| :--- | ---: | :--- |
| `{apk_name}` | {size_mb:.2f} MB | `{digest}` |

> 本 APK 由 GitHub Actions 自动构建。配置正式签名 Secrets 时使用项目正式密钥签名，后续同签名版本可直接覆盖安装。

## ✨ 更新内容

{highlights}

## 📱 安装与定时提示

1. 要求 **Android 8.0 (API 26)+**。若之前安装的是不同签名的包（例如本地 Debug 编译包），需先卸载再安装。
2. **国产 ROM（尤其荣耀 MagicOS）**：若发现定时到点没换，请检查系统「应用启动管理」是否默认为「自动管理」（会强行停止并注销闹钟）。改为**手动管理**并勾选「允许自启动」「允许后台活动」即可。日常上滑清后台不影响定时，避免点「强行停止」。
3. 详细说明与真机截图：[中文文档]({REPO_URL}/blob/main/README.md) · [English]({REPO_URL}/blob/main/README_EN.md)

---

<p align="center"><a href="{REPO_URL}/commits/{tag}">查看该版本完整提交历史</a></p>
"""
    out_path.write_text(body, encoding="utf-8", newline="\n")
    print(f"Wrote release notes to {out_path} ({len(body)} chars)")


if __name__ == "__main__":
    main()
