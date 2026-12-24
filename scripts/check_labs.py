#!/usr/bin/env python3
"""Tech Labs 轻量底线校验脚本（仅依赖 Python 标准库）。

检查内容：
1. 目录与命名底线：顶层目录仅允许保留目录与小写 kebab-case 的 <topic>；每个实验位于 <topic>/<slug>/
2. 实验 README 底线：每个 <topic>/<slug>/ 须有 README.md，包含一级标题、对应笔记链接与运行命令代码块
3. 公开脱敏底线：拦截敏感文件（.env、私钥/证书）、超大文件、私钥头、常见凭据 Token 与内网 IPv4 字面量
4. 跨仓回链校验（可选 --notes-dir）：验证 README.md 中的 Tech Notes 链接指向真实存在的笔记文件

行内豁免语法（仅用于有明确理由和到期日的特例）：
<!-- check-labs:ignore <rule-id> reason=<原因> expires=YYYY-MM-DD -->
或代码注释形式：
# check-labs:ignore <rule-id> reason=<原因> expires=YYYY-MM-DD
// check-labs:ignore <rule-id> reason=<原因> expires=YYYY-MM-DD
"""

from __future__ import annotations

import argparse
import datetime as dt
import os
import re
import sys
from dataclasses import dataclass
from pathlib import Path
from urllib.parse import urlparse

RESERVED_TOP_DIRS = {".git", ".github", "scripts"}
IGNORED_WALK_DIRS = {
    ".git",
    ".gradle",
    ".idea",
    ".mypy_cache",
    ".next",
    ".pytest_cache",
    ".ruff_cache",
    ".scratch",
    ".turbo",
    ".venv",
    ".vscode",
    "__pycache__",
    "build",
    "dist",
    "node_modules",
    "target",
    "venv",
}
KEBAB_RE = re.compile(r"^[a-z0-9]+(?:-[a-z0-9]+)*$")
IGNORE_RE = re.compile(
    r"(?:<!--|#|//)\s*check-labs:ignore\s+([a-z0-9/_-]+)\s+reason=(.+?)\s+expires=(\d{4}-\d{2}-\d{2})(?:\s*-->)?"
)
NOTES_SITE_PREFIX = "https://daihaowxg.github.io/tech-notes/"
NOTES_REPO_PREFIX = "https://github.com/daihaowxg/tech-notes"
NOTES_LINK_RE = re.compile(r"https://daihaowxg\.github\.io/tech-notes/([^\s)\]>\"']+)")
H1_RE = re.compile(r"^#\s+\S+", re.M)
CODE_FENCE_RE = re.compile(r"^```", re.M)

FORBIDDEN_FILENAMES = {".env", ".env.local", ".env.production", ".env.development"}
FORBIDDEN_SUFFIXES = {".pem", ".key", ".p12", ".jks", ".pfx"}
MAX_FILE_BYTES = 5 * 1024 * 1024

SECRET_PATTERNS: list[tuple[str, re.Pattern[str], str]] = [
    (
        "security/private-key",
        re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |DSA |PGP )?PRIVATE KEY-----"),
        "检测到私钥内容片段",
    ),
    (
        "security/token",
        re.compile(
            r"\b(?:ghp_[A-Za-z0-9]{20,}|gho_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}"
            r"|AKIA[0-9A-Z]{16}|sk-[A-Za-z0-9]{20,}|xox[baprs]-[A-Za-z0-9-]{10,})\b"
        ),
        "检测到疑似明文 Token / Access Key",
    ),
]

PRIVATE_IPV4_RE = re.compile(
    r"(?<![0-9.])("
    r"10(?:\.(?:25[0-5]|2[0-4]\d|1?\d?\d)){3}"
    r"|172\.(?:1[6-9]|2\d|3[01])(?:\.(?:25[0-5]|2[0-4]\d|1?\d?\d)){2}"
    r"|192\.168(?:\.(?:25[0-5]|2[0-4]\d|1?\d?\d)){2}"
    r")(?![0-9.])"
)


@dataclass
class Issue:
    rule: str
    location: str
    message: str
    fix: str


def parse_line_ignore(line: str, today: dt.date, location: str) -> tuple[set[str], list[Issue]]:
    ignored: set[str] = set()
    issues: list[Issue] = []
    for match in IGNORE_RE.finditer(line):
        rule_id, expires_str = match.group(1), match.group(3)
        try:
            exp = dt.date.fromisoformat(expires_str)
        except ValueError:
            issues.append(
                Issue(
                    rule="meta/ignore-syntax",
                    location=location,
                    message=f"豁免到期日格式无效：{expires_str}",
                    fix="将 expires 改为合法的 YYYY-MM-DD 日期，或删除豁免并修复原问题。",
                )
            )
            continue
        if exp < today:
            issues.append(
                Issue(
                    rule="meta/ignore-expired",
                    location=location,
                    message=f"规则 {rule_id} 的行内豁免已于 {expires_str} 过期",
                    fix="修复该问题并移除 check-labs:ignore 注释，或确认后更新到期日。",
                )
            )
        else:
            ignored.add(rule_id)
    return ignored, issues


def is_binary_bytes(sample: bytes) -> bool:
    return b"\x00" in sample


def iter_repo_files(root: Path) -> list[Path]:
    files: list[Path] = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in IGNORED_WALK_DIRS)
        for filename in sorted(filenames):
            files.append(Path(dirpath) / filename)
    return files


def check_structure_and_readmes(
    root: Path, today: dt.date, notes_dir: Path | None
) -> tuple[list[Issue], int]:
    issues: list[Issue] = []
    lab_count = 0

    for entry in sorted(root.iterdir()):
        if not entry.is_dir():
            continue
        if entry.name in RESERVED_TOP_DIRS:
            continue
        if entry.name.startswith("."):
            continue

        if not KEBAB_RE.match(entry.name):
            issues.append(
                Issue(
                    rule="structure/topic-name",
                    location=entry.name,
                    message=f"主题目录名 '{entry.name}' 不符合小写 kebab-case 规范",
                    fix="将主题目录重命名为小写字母、数字和连字符组合（例如 backend、java-concurrency）。",
                )
            )
            continue

        topic_children = sorted(p for p in entry.iterdir() if not p.name.startswith("."))
        subdirs = [p for p in topic_children if p.is_dir()]
        loose_files = [p for p in topic_children if p.is_file() and p.name != "README.md"]

        for loose in loose_files:
            rel = loose.relative_to(root).as_posix()
            issues.append(
                Issue(
                    rule="structure/loose-file",
                    location=rel,
                    message="主题目录下不应直接散落代码文件，应放入 <topic>/<slug>/ 实验子目录",
                    fix=f"创建 {entry.name}/<slug>/ 子目录并将该文件移入其中。",
                )
            )

        if not subdirs:
            issues.append(
                Issue(
                    rule="structure/empty-topic",
                    location=entry.name,
                    message=f"主题目录 '{entry.name}' 下没有任何实验子目录",
                    fix=f"新增 {entry.name}/<slug>/ 实验目录，或删除空主题目录。",
                )
            )
            continue

        for lab_dir in subdirs:
            rel_lab = lab_dir.relative_to(root).as_posix()
            if not KEBAB_RE.match(lab_dir.name):
                issues.append(
                    Issue(
                        rule="structure/slug-name",
                        location=rel_lab,
                        message=f"实验目录名 '{lab_dir.name}' 不符合小写 kebab-case 规范",
                        fix="重命名为与 tech-notes 对应的 kebab-case slug（如 retry-backoff）。",
                    )
                )
                continue

            lab_count += 1
            readme = lab_dir / "README.md"
            if not readme.is_file():
                issues.append(
                    Issue(
                        rule="readme/missing",
                        location=rel_lab,
                        message="实验目录缺少 README.md",
                        fix=f"新增 {rel_lab}/README.md，写明对应笔记链接与运行方式。",
                    )
                )
                continue

            content = readme.read_text(encoding="utf-8")
            rel_readme = readme.relative_to(root).as_posix()
            file_ignores: set[str] = set()
            for idx, line in enumerate(content.splitlines(), start=1):
                ignored, ignore_issues = parse_line_ignore(line, today, f"{rel_readme}:{idx}")
                file_ignores.update(ignored)
                issues.extend(ignore_issues)

            if "readme/title" not in file_ignores and not H1_RE.search(content):
                issues.append(
                    Issue(
                        rule="readme/title",
                        location=rel_readme,
                        message="README.md 缺少一级标题（# 标题）",
                        fix="在 README.md 顶部补充一级标题。",
                    )
                )

            if (
                "readme/notes-link" not in file_ignores
                and NOTES_SITE_PREFIX not in content
                and NOTES_REPO_PREFIX not in content
            ):
                issues.append(
                    Issue(
                        rule="readme/notes-link",
                        location=rel_readme,
                        message="README.md 未包含指向 Tech Notes 的对应笔记链接",
                        fix=(
                            f"补充对应笔记链接（如 https://daihaowxg.github.io/tech-notes/notes/{rel_lab}/），"
                            "若为独立实验可加 check-labs:ignore 注释。"
                        ),
                    )
                )

            if "readme/run-command" not in file_ignores and not CODE_FENCE_RE.search(content):
                issues.append(
                    Issue(
                        rule="readme/run-command",
                        location=rel_readme,
                        message="README.md 缺少包含运行/验证命令的代码块（```）",
                        fix="补充本地运行和验证命令的代码块，确保实验可直接复现。",
                    )
                )

            if notes_dir is not None and "notes/link-exists" not in file_ignores:
                issues.extend(check_notes_links(content, rel_readme, notes_dir))

    return issues, lab_count


def check_notes_links(content: str, rel_readme: str, notes_dir: Path) -> list[Issue]:
    issues: list[Issue] = []
    notes_content_root = notes_dir / "content"
    if not notes_content_root.is_dir():
        issues.append(
            Issue(
                rule="notes/dir-invalid",
                location=str(notes_dir),
                message=f"--notes-dir 指向的目录中缺少 content/：{notes_dir}",
                fix="确认 --notes-dir 指向 tech-notes 仓库根目录。",
            )
        )
        return issues

    for match in NOTES_LINK_RE.finditer(content):
        raw_url = match.group(0).rstrip(".,;:")
        parsed = urlparse(raw_url)
        subpath = parsed.path.removeprefix("/tech-notes/").strip("/")
        if not subpath:
            continue
        candidates = [
            notes_content_root / f"{subpath}.md",
            notes_content_root / subpath / "index.md",
            notes_content_root / subpath / "_index.md",
        ]
        if not any(c.is_file() for c in candidates):
            issues.append(
                Issue(
                    rule="notes/link-exists",
                    location=rel_readme,
                    message=f"对应笔记链接在本地 tech-notes 中找不到源文件：{raw_url}",
                    fix=f"核对笔记路径是否存在于 {notes_content_root / subpath}，或修正 README.md 中的链接。",
                )
            )
    return issues


def check_security_and_hygiene(root: Path, today: dt.date) -> list[Issue]:
    issues: list[Issue] = []
    self_script = Path(__file__).resolve()

    for path in iter_repo_files(root):
        rel = path.relative_to(root).as_posix()

        if path.name in FORBIDDEN_FILENAMES or (
            path.name.startswith(".env.") and path.name != ".env.example"
        ):
            issues.append(
                Issue(
                    rule="security/forbidden-file",
                    location=rel,
                    message=f"禁止在公开仓库中提交环境配置文件：{path.name}",
                    fix="移除该文件并改用不含真实凭据的 .env.example。",
                )
            )
            continue

        if path.suffix.lower() in FORBIDDEN_SUFFIXES:
            issues.append(
                Issue(
                    rule="security/forbidden-file",
                    location=rel,
                    message=f"禁止在公开仓库中提交密钥/证书文件：{path.name}",
                    fix="移除该密钥或证书文件，并在文档中说明如何本地临时生成。",
                )
            )
            continue

        size = path.stat().st_size
        if size > MAX_FILE_BYTES:
            issues.append(
                Issue(
                    rule="hygiene/file-size",
                    location=rel,
                    message=f"文件体积超过上限（{size / (1024 * 1024):.2f} MiB > 5 MiB）",
                    fix="移除大体积二进制/产物文件，或在运行脚本中按需生成。",
                )
            )
            continue

        if path.resolve() == self_script:
            continue

        raw = path.read_bytes()
        if is_binary_bytes(raw[:4096]):
            continue

        try:
            text = raw.decode("utf-8")
        except UnicodeDecodeError:
            continue

        for idx, line in enumerate(text.splitlines(), start=1):
            loc = f"{rel}:{idx}"
            ignored, ignore_issues = parse_line_ignore(line, today, loc)
            issues.extend(ignore_issues)

            for rule_id, pattern, desc in SECRET_PATTERNS:
                if rule_id not in ignored and pattern.search(line):
                    issues.append(
                        Issue(
                            rule=rule_id,
                            location=loc,
                            message=desc,
                            fix="删除真实密钥或凭据，改用环境变量或明显占位符。",
                        )
                    )

            if "security/private-ip" not in ignored:
                ip_match = PRIVATE_IPV4_RE.search(line)
                if ip_match:
                    issues.append(
                        Issue(
                            rule="security/private-ip",
                            location=loc,
                            message=f"检测到疑似私网 IPv4 地址：{ip_match.group(1)}",
                            fix="替换为 127.0.0.1 或 RFC 5737 示例网段（如 192.0.2.10），或添加 check-labs:ignore 说明理由。",
                        )
                    )

    return issues


def main() -> int:
    parser = argparse.ArgumentParser(description="Tech Labs 轻量底线校验脚本")
    parser.add_argument(
        "--notes-dir",
        type=Path,
        default=None,
        help="可选：本地 tech-notes 仓库根目录，启用后同步校验 README 中的笔记回链是否存在",
    )
    args = parser.parse_args()

    root = Path(__file__).resolve().parent.parent
    today = dt.date.today()

    issues: list[Issue] = []
    structure_issues, lab_count = check_structure_and_readmes(root, today, args.notes_dir)
    issues.extend(structure_issues)
    issues.extend(check_security_and_hygiene(root, today))

    if issues:
        print(f"✗ 校验失败：发现 {len(issues)} 个问题（已扫描 {lab_count} 个实验）\n", file=sys.stderr)
        for item in issues:
            print(f"[{item.rule}] {item.location}", file=sys.stderr)
            print(f"  原因：{item.message}", file=sys.stderr)
            print(f"  修复：{item.fix}", file=sys.stderr)
        return 1

    notes_msg = f"，并已核对笔记仓 {args.notes_dir}" if args.notes_dir else ""
    print(f"✓ 校验通过：共检查 {lab_count} 个实验，结构规范与脱敏底线均正常{notes_msg}。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
