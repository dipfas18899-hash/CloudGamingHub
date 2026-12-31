#!/usr/bin/env python3
"""
Automated catalog sync script for Cloud Gaming Hub.

Fetches public game catalogs from NVIDIA GeForce NOW and Xbox Cloud Gaming endpoints,
merges with curated OnePlay / JioGames India entries in catalog/games.json, deduplicates
by normalized title, enriches metadata, and writes updated catalog/games.json.
"""

from __future__ import annotations

import json
import re
import sys
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CATALOG_PATH = ROOT / "catalog" / "games.json"

GFN_PUBLIC_URL = "https://static.nvidiagrid.net/supported-public-game-list/locales/gfnpc-en-US.json"
XBOX_SIGLS_URL = (
    "https://catalog.gamepass.com/sigls/v2"
    "?id=29a81209-df6f-41fd-a528-2ae6b91f719c&language=en-in&market=IN"
)
REQUEST_TIMEOUT_SEC = 20
USER_AGENT = "CloudGamingHub-CatalogBot/1.0 (+https://github.com/dipfas18899-hash/CloudGamingHub)"


def slugify(value: str) -> str:
    slug = re.sub(r"[^a-z0-9]+", "-", value.lower()).strip("-")
    return slug or "game"


def fetch_json(url: str) -> object | None:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(req, timeout=REQUEST_TIMEOUT_SEC) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except (urllib.error.URLError, TimeoutError, json.JSONDecodeError) as exc:
        print(f"[warn] Could not fetch {url}: {exc}", file=sys.stderr)
        return None


def extract_steam_app_id(steam_url: str) -> int | None:
    match = re.search(r"/app/(\d+)", steam_url or "")
    return int(match.group(1)) if match else None


def steam_art_urls(app_id: int | None) -> tuple[str, str, str]:
    if not app_id:
        return "", "", ""
    base = f"https://cdn.akamai.steamstatic.com/steam/apps/{app_id}"
    return f"{base}/library_hero.jpg", f"{base}/logo.png", f"{base}/header.jpg"


def merge_gfn_games(games_by_id: dict[str, dict]) -> int:
    data = fetch_json(GFN_PUBLIC_URL)
    if not isinstance(data, list):
        return 0
    added = 0
    for item in data[:120]:
        if not isinstance(item, dict):
            continue
        title = str(item.get("title", "")).strip()
        if not title:
            continue
        gid = slugify(title)
        steam_id = extract_steam_app_id(str(item.get("steamUrl", "")))
        hero, logo, cover = steam_art_urls(steam_id)
        genres = item.get("genres") or []
        genre = genres[0] if genres else "Action"
        studio = str(item.get("publisher") or "NVIDIA Cloud Partner").strip()

        if gid in games_by_id:
            entry = games_by_id[gid]
            if "GEFORCE_NOW" not in entry.setdefault("providers", []):
                entry["providers"].append("GEFORCE_NOW")
            entry.setdefault("launchUrls", {}).setdefault("GEFORCE_NOW", "https://play.geforcenow.com")
            if not entry.get("heroUrl") and hero:
                entry["heroUrl"] = hero
            if not entry.get("logoUrl") and logo:
                entry["logoUrl"] = logo
            if not entry.get("coverUrl") and cover:
                entry["coverUrl"] = cover
        else:
            games_by_id[gid] = {
                "id": gid,
                "title": title,
                "studio": studio,
                "genre": genre,
                "description": f"Stream {title} instantly on GeForce NOW.",
                "providers": ["GEFORCE_NOW"],
                "launchUrls": {"GEFORCE_NOW": "https://play.geforcenow.com"},
                "heroUrl": hero,
                "logoUrl": logo,
                "coverUrl": cover,
                "altCoverUrls": [cover] if cover else [],
                "accentColorHex": "#2CE684",
                "resolutionLabel": "1080p 60FPS",
                "regionLabel": "Singapore / IN",
                "steamAppId": steam_id,
            }
            added += 1
    return added


def check_xbox_catalog_count() -> int:
    data = fetch_json(XBOX_SIGLS_URL)
    if not isinstance(data, list):
        return 0
    return sum(1 for item in data if isinstance(item, dict) and item.get("id"))


def main() -> int:
    if CATALOG_PATH.exists():
        existing = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
    else:
        existing = {"version": 1, "games": []}

    games_by_id: dict[str, dict] = {
        g["id"]: g for g in existing.get("games", []) if isinstance(g, dict) and g.get("id")
    }

    gfn_added = merge_gfn_games(games_by_id)
    xbox_ids_seen = check_xbox_catalog_count()

    updated = {
        "version": int(existing.get("version", 1)),
        "updatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sourceSummary": (
            f"Automated sync • {len(games_by_id)} titles "
            f"(+{gfn_added} from GeForce NOW public list, {xbox_ids_seen} Xbox IN SKUs observed)"
        ),
        "games": sorted(games_by_id.values(), key=lambda x: x.get("title", "").lower()),
    }

    CATALOG_PATH.parent.mkdir(parents=True, exist_ok=True)
    CATALOG_PATH.write_text(json.dumps(updated, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"[ok] Wrote {len(updated['games'])} games to {CATALOG_PATH}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
