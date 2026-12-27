#!/usr/bin/env python3
"""Deploy ./site to an existing Cloudflare Pages Direct Upload project.

Requires:
  pip install requests blake3

Environment:
  CLOUDFLARE_API_TOKEN  API token with Cloudflare Pages: Edit
  CLOUDFLARE_ACCOUNT_ID account ID
  PAGES_PROJECT         Pages project name (default: legado-duo)
"""

from __future__ import annotations

import base64
import json
import mimetypes
import os
import sys
from pathlib import Path

import blake3
import requests

API = "https://api.cloudflare.com/client/v4"
PROJECT = os.environ.get("PAGES_PROJECT", "legado-duo")
SPECIAL_FILES = {"_worker.js", "_headers", "_redirects", "_routes.json"}
IGNORED_FILES = {"README.md", ".DS_Store"}


def content_type(path: Path) -> str:
    guessed, _ = mimetypes.guess_type(path.name)
    return guessed or "application/octet-stream"


def asset_hash(data: bytes, path: Path) -> str:
    encoded = base64.b64encode(data)
    extension = path.suffix[1:].lower().encode()
    return blake3.blake3(encoded + extension).hexdigest()[:32]


def check(response: requests.Response, label: str) -> dict:
    try:
        body = response.json()
    except ValueError:
        body = {}
    if not response.ok or not body.get("success"):
        errors = body.get("errors") or response.text[:500]
        print(f"{label} failed: HTTP {response.status_code} {errors}", file=sys.stderr)
        raise SystemExit(1)
    return body


def main() -> None:
    token = os.environ.get("CLOUDFLARE_API_TOKEN")
    account = os.environ.get("CLOUDFLARE_ACCOUNT_ID")
    if not token or not account:
        print("Set CLOUDFLARE_API_TOKEN and CLOUDFLARE_ACCOUNT_ID.", file=sys.stderr)
        raise SystemExit(2)

    root = Path(__file__).resolve().parents[2] / "site"
    if not (root / "index.html").is_file():
        print(f"No index.html in {root}", file=sys.stderr)
        raise SystemExit(2)

    api_headers = {"Authorization": f"Bearer {token}"}
    token_response = requests.get(
        f"{API}/accounts/{account}/pages/projects/{PROJECT}/upload-token",
        headers=api_headers,
        timeout=30,
    )
    upload_token = check(token_response, "Get upload token")["result"]["jwt"]
    upload_headers = {"Authorization": f"Bearer {upload_token}"}

    manifest: dict[str, str] = {}
    assets: dict[str, tuple[bytes, str]] = {}
    for path in sorted(root.rglob("*")):
        if not path.is_file():
            continue
        relative = path.relative_to(root).as_posix()
        if relative.split("/", 1)[0] in SPECIAL_FILES or relative in IGNORED_FILES:
            continue
        data = path.read_bytes()
        digest = asset_hash(data, path)
        manifest[f"/{relative}"] = digest
        assets.setdefault(digest, (data, content_type(path)))

    missing_response = requests.post(
        f"{API}/pages/assets/check-missing",
        headers=upload_headers,
        json={"hashes": list(assets)},
        timeout=60,
    )
    missing = check(missing_response, "Check missing assets")["result"]

    batch: list[dict] = []
    batch_bytes = 0
    for digest in missing:
        data, mime = assets[digest]
        entry = {
            "key": digest,
            "value": base64.b64encode(data).decode(),
            "metadata": {"contentType": mime},
            "base64": True,
        }
        batch.append(entry)
        batch_bytes += len(entry["value"])
        if len(batch) >= 100 or batch_bytes >= 24 * 1024 * 1024:
            upload_response = requests.post(
                f"{API}/pages/assets/upload",
                headers=upload_headers,
                json=batch,
                timeout=120,
            )
            check(upload_response, "Upload assets")
            batch = []
            batch_bytes = 0
    if batch:
        upload_response = requests.post(
            f"{API}/pages/assets/upload",
            headers=upload_headers,
            json=batch,
            timeout=120,
        )
        check(upload_response, "Upload assets")

    files = {}
    for name, mime in (
        ("_worker.js", "application/javascript+module"),
        ("_headers", "text/plain"),
        ("_redirects", "text/plain"),
    ):
        path = root / name
        if path.is_file():
            files[name] = (name, path.read_bytes(), mime)

    deployment_response = requests.post(
        f"{API}/accounts/{account}/pages/projects/{PROJECT}/deployments",
        headers=api_headers,
        data={
            "manifest": json.dumps(manifest, ensure_ascii=False),
            "branch": "main",
            "commit_message": "Deploy 阅读·DUO release page",
        },
        files=files,
        timeout=180,
    )
    deployment = check(deployment_response, "Create deployment")["result"]
    print(json.dumps({
        "project": PROJECT,
        "files": len(manifest),
        "uploaded_assets": len(missing),
        "deployment_id": deployment.get("id"),
        "url": deployment.get("url"),
        "environment": deployment.get("environment"),
    }, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
