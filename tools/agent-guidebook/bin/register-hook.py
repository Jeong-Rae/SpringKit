"""Register the shared Guidebook command without rewriting other Codex settings."""
import fcntl
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import tomllib

COMMAND = '"$HOME/.local/bin/guidebook" post-tool-use'
PREVIOUS = '"$HOME/.local/bin/guidebook" hook'
MATCHER = "^(apply_patch|Bash)$"
BLOCK = f"""[[hooks.PostToolUse]]
matcher = "{MATCHER}"

[[hooks.PostToolUse.hooks]]
type = "command"
command = '{COMMAND}'
timeout = 10
"""


def updated(text):
    config = tomllib.loads(text)
    for group in config.get("hooks", {}).get("PostToolUse", []):
        for hook in group.get("hooks", []):
            command = hook.get("command", "")
            if command == COMMAND and group.get("matcher") == MATCHER:
                return text
            legacy = command == PREVIOUS or (
                "AGENT_GUIDEBOOK_APP_EXECUTABLE=" in command
                and "tools/agent-guidebook/bin/post-tool-use.sh" in command
            )
            if legacy and group.get("matcher") == MATCHER:
                original = f"command = '{command}'"
                if text.splitlines().count(original) != 1:
                    raise SystemExit("기존 Guidebook 명령의 위치를 확인해 주세요.")
                return text.replace(original, f"command = '{COMMAND}'", 1)
    return text + ("\n" if text else "") + BLOCK


def register():
    git = subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True)
    if git.returncode:
        raise SystemExit("Git 작업 디렉터리에서 실행하세요.")
    directory = Path(git.stdout.rstrip("\n")) / ".codex"
    path = directory / "config.toml"
    if directory.is_symlink() or path.is_symlink():
        raise SystemExit("심볼릭 링크로 연결된 Codex 설정은 변경할 수 없습니다.")
    directory.mkdir(exist_ok=True)
    fd = os.open(directory, os.O_DIRECTORY)
    try:
        fcntl.flock(fd, fcntl.LOCK_EX)
        text = path.read_text() if path.exists() else ""
        result = updated(text)
        if result != text:
            tomllib.loads(result)
            with tempfile.NamedTemporaryFile(mode="w", dir=directory, delete=False) as temp:
                temp.write(result)
            os.replace(temp.name, path)
        print(path)
    finally:
        os.close(fd)


# 이전 버전에서 등록한 hook 명령으로 전달되는 Codex 입력도 처리합니다.
if not sys.stdin.isatty() and (payload := sys.stdin.buffer.read()):
    raise SystemExit(subprocess.run([str(Path(__file__).parents[1] / "hooks/post-tool-use.sh")], input=payload).returncode)
register()
