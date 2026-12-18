#!/usr/bin/env python3
"""Push the local migrate-26.3 branch to the GitHub fork via the REST API.

`git push` through the proxy fails on github.com ("CONNECT tunnel failed,
response 502"), and python urllib hits the same flaky tunnel, but curl against
api.github.com is stable. So this script shells out to curl for every API call
and replays the missing commits with the Git Data API
(blob -> tree -> commit -> ref update).
"""
import base64
import json
import os
import subprocess
import sys
import tempfile
import time

REPO = "JiangChenYu01/NeoSync"
BRANCH = "migrate-26.3"
API = "https://api.github.com"
ROOT = r"D:\NeoSync"


def credential():
    out = subprocess.run(
        ["git", "credential", "fill"],
        input="protocol=https\nhost=github.com\n\n",
        capture_output=True,
        text=True,
    ).stdout
    for line in out.splitlines():
        if line.startswith("password="):
            return line.split("=", 1)[1]
    sys.exit("no github credential found")


TOKEN = credential()


def api(method, path, body=None, attempts=6):
    body_file = None
    if body is not None:
        # pass the payload through a temp file: base64 blobs overflow the
        # Windows command-line length limit otherwise
        body_file = os.path.join(tempfile.gettempdir(), "gh_api_body.json")
        with open(body_file, "w", encoding="utf-8") as fh:
            json.dump(body, fh)

    last = ""
    for attempt in range(attempts):
        for noproxy in ("*", ""):
            cmd = [
                "curl", "-sS", "--max-time", "60", "-X", method,
                "-H", f"Authorization: Bearer {TOKEN}",
                "-H", "Accept: application/vnd.github+json",
                "-H", "X-GitHub-Api-Version: 2022-11-28",
            ]
            if noproxy:
                cmd += ["--noproxy", noproxy]
            if body_file:
                cmd += ["-H", "Content-Type: application/json", "-d", f"@{body_file}"]
            cmd.append(f"{API}{path}")
            res = subprocess.run(cmd, capture_output=True, text=True)
            if res.returncode == 0 and res.stdout.strip():
                try:
                    payload = json.loads(res.stdout)
                except json.JSONDecodeError:
                    last = f"non-JSON: {res.stdout[:300]}"
                    continue
                if isinstance(payload, dict) and payload.get("message") and "sha" not in payload:
                    last = f"{method} {path} -> {payload.get('message')}"
                    break
                return payload
            last = (res.stderr or res.stdout).strip()[:300]
            print(f"    retry ({method} {path}, noproxy={noproxy or 'proxy'}): {last}", flush=True)
        time.sleep(2 + attempt * 3)
    raise SystemExit(f"api call failed after {attempts} attempts: {method} {path}: {last}")


def git(*args):
    return subprocess.run(
        ["git", *args], cwd=ROOT, capture_output=True, text=True
    ).stdout.strip()


def main():
    remote = api("GET", f"/repos/{REPO}/branches/{BRANCH}")["commit"]["sha"]
    local = git("rev-parse", "HEAD")
    print(f"remote={remote}\nlocal ={local}")
    if remote == local:
        print("already in sync")
        return

    rev_list = git("rev-list", "--reverse", f"{remote}..{local}").splitlines()
    print(f"commits to replay: {len(rev_list)}")

    parent = remote
    for sha in rev_list:
        raw = git("show", "-s", "--format=%an%n%ae%n%B", sha).splitlines()
        name, email = raw[0], raw[1]
        message = "\n".join(raw[2:]).strip()
        base_tree = git("rev-parse", f"{parent}^{{tree}}")

        entries = []
        for line in git("diff", "--name-status", parent, sha).splitlines():
            if not line.strip():
                continue
            status, _, path = line.partition("\t")
            path = path.strip()
            if status.startswith("D"):
                entries.append({"path": path, "mode": "100644", "type": "blob", "sha": None})
                continue
            full = os.path.join(ROOT, path)
            with open(full, "rb") as fh:
                content = fh.read()
            blob = api("POST", f"/repos/{REPO}/git/blobs", {
                "content": base64.b64encode(content).decode(),
                "encoding": "base64",
            })
            mode = "100755" if os.access(full, os.X_OK) else "100644"
            entries.append({"path": path, "mode": mode, "type": "blob", "sha": blob["sha"]})

        new_tree = api("POST", f"/repos/{REPO}/git/trees",
                       {"base_tree": base_tree, "tree": entries})["sha"]
        commit = api("POST", f"/repos/{REPO}/git/commits", {
            "message": message,
            "tree": new_tree,
            "parents": [parent],
            "author": {"name": name, "email": email},
            "committer": {"name": name, "email": email},
        })
        parent = commit["sha"]
        print(f"  replayed {sha[:7]} -> {commit['sha'][:7]}  ({message.splitlines()[0]})")

    api("PATCH", f"/repos/{REPO}/git/refs/heads/{BRANCH}", {"sha": parent, "force": False})
    print(f"branch {BRANCH} now at {parent}")


if __name__ == "__main__":
    main()
