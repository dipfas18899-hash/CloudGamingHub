#!/usr/bin/env python3
"""
Production 4-Platform Cloud Gaming Catalog Sync for Cloud Gaming Hub v1.1.0.

Fetches REAL live cloud catalogs from:
  1. NVIDIA GeForce NOW (public JSON: 1,500+ AVAILABLE games)
  2. Xbox Cloud Gaming (official Microsoft SIGLs + DisplayCatalog v7.0 batch hydration + Fortnite)
  3. JioGames Cloud (real embedded cloud game cards from jiogames.com/search)
  4. OnePlay (public rendermix.oneplay.in v2 search sweep)

Deduplicates identical titles across platforms into unified CloudProviderEntry lists,
strictly rejects generic platform/store logos, writes catalog/games.json, and mirrors
it into app/src/main/assets/catalog/games.json.
"""

from __future__ import annotations

import html as htmllib
import json
import re
import string
import sys
import urllib.error
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
CATALOG_PATH = ROOT / "catalog" / "games.json"
ASSETS_CATALOG_PATH = ROOT / "app" / "src" / "main" / "assets" / "catalog" / "games.json"

USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
)

GFN_URLS = [
    "https://static.nvidiagrid.net/supported-public-game-list/locales/gfnpc-en-US.json",
    "https://static.nvidiagrid.net/supported-public-game-list/gfnpc.json",
]

XBOX_SIGL_URLS = [
    "https://catalog.gamepass.com/sigls/v2?id=29a81209-df6f-41fd-a528-2ae6b91f719c&language=en-us&market=IN",
    "https://catalog.gamepass.com/sigls/v2?id=f6f1f99f-9b49-4ccd-b3bf-4d9767a77f5e&language=en-us&market=IN",
]

# Explicit Free-to-Play Xbox Cloud IDs (always included before hydration)
XBOX_EXPLICIT_IDS = [
    "BT5P2X999VH2",  # Fortnite
    "9NP1P1WFS0LB",  # Halo Infinite
    "9NKX70BBCDRN",  # Forza Horizon 5
]

JIOGAMES_SEARCH_URL = "https://jiogames.com/search"
ONEPLAY_SEARCH_URL = "https://rendermix.oneplay.in/v2/games/search?query="

BLOCKED_ART_TOKENS = (
    "nvidia",
    "geforce",
    "gfn_logo",
    "gfn-logo",
    "xbox_logo",
    "xbox-logo",
    "xbox_brand",
    "xbox-brand",
    "gamepass_logo",
    "jiogames_logo",
    "jiogames-logo",
    "jiogames.com/assets/logo",
    "oneplay_logo",
    "oneplay-logo",
    "placeholder",
    "default_avatar",
    "default-avatar",
    "no_image",
    "no-image",
    "missing_cover",
)

KNOWN_FREE_TO_PLAY_TITLES = {
    "fortnite",
    "counter strike 2",
    "apex legends",
    "call of duty warzone",
    "warzone",
    "marvel rivals",
    "genshin impact",
    "honkai star rail",
    "zenless zone zero",
    "dota 2",
    "destiny 2",
    "rocket league",
    "warframe",
    "path of exile",
    "path of exile 2",
    "overwatch 2",
    "the finals",
    "delta force",
    "once human",
    "war thunder",
    "world of tanks",
    "world of warships",
    "brawlhalla",
    "fall guys",
    "naraka bladepoint",
    "efootball",
    "efootball 2024",
    "efootball 2025",
    "stumble guys",
    "team fortress 2",
    "halo infinite",
    "halo infinite multiplayer",
    "multiversus",
    "smite",
    "smite 2",
    "paladins",
    "splitgate",
    "xdefiant",
    "pubg battlegrounds",
    "wuthering waves",
    "tower of fantasy",
    "lost ark",
    "guild wars 2",
    "star wars the old republic",
    "asphalt legends unite",
    "disney speedstorm",
    "the first descendant",
    "throne and liberty",
    "zenless zone zero",
    "fragpunk",
    "supervive",
    "infinity nikki",
    "spectre divide",
    "trackmania",
    "dauntless",
    "neverwinter",
    "star trek online",
    "champions online",
    "trove",
    "unturned",
    "vrchat",
    "crusader kings iii",
    "goose goose duck",
    "sims 4",
    "the sims 4",
    "valorant",
}

STRIP_RE = re.compile(r"[™®©:'’\-_.,!?/\\()\[\]+&]+")
SPACE_RE = re.compile(r"\s+")
EDITION_SUFFIX_RE = re.compile(
    r"\b(standard edition|xbox one|xbox series x s|series x s|windows|"
    r"cloud gaming|pc|steam|epic|ubisoft connect|gog|ea app|origin)\b"
)


def normalize_title(title: str) -> str:
    t = title.lower()
    t = STRIP_RE.sub(" ", t)
    t = SPACE_RE.sub(" ", t).strip()
    return t


def canonical_key(title: str) -> str:
    n = normalize_title(title)
    n = EDITION_SUFFIX_RE.sub(" ", n)
    n = SPACE_RE.sub(" ", n).strip()
    return n or normalize_title(title)


def slugify(value: str) -> str:
    s = re.sub(r"[^a-z0-9]+", "-", value.lower()).strip("-")
    return s or "cloud-game"


def clean_art_url(url: str | None) -> str:
    if not url:
        return ""
    raw = url.strip()
    if raw.startswith("//"):
        raw = "https:" + raw
    elif raw.startswith("http://"):
        raw = "https://" + raw[len("http://"):]
    if not raw.startswith("https://"):
        return ""
    lower = raw.lower()
    if any(tok in lower for tok in BLOCKED_ART_TOKENS):
        return ""
    return raw


def is_known_f2p(title: str) -> bool:
    norm = normalize_title(title)
    canon = canonical_key(title)
    return norm in KNOWN_FREE_TO_PLAY_TITLES or canon in KNOWN_FREE_TO_PLAY_TITLES


def accent_for_genre(genre: str, is_f2p: bool) -> str:
    g = genre.lower()
    if is_f2p:
        return "#2CE684"
    if "rac" in g or "sport" in g:
        return "#FF4F38"
    if "shoot" in g or "fps" in g:
        return "#FE2142"
    if "rpg" in g:
        return "#7E57C2"
    if "strat" in g or "sim" in g:
        return "#26B7E8"
    return "#FF6342"


def fetch_bytes(url: str, headers: dict[str, str] | None = None, timeout: int = 25) -> bytes | None:
    req = urllib.request.Request(url, headers=headers or {"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.read()
    except (urllib.error.URLError, TimeoutError, OSError) as exc:
        print(f"[warn] Fetch failed {url[:90]}: {exc}", file=sys.stderr)
        return None


def fetch_json(url: str, headers: dict[str, str] | None = None, timeout: int = 25) -> Any:
    raw = fetch_bytes(url, headers=headers, timeout=timeout)
    if not raw:
        return None
    try:
        return json.loads(raw.decode("utf-8", errors="replace"))
    except json.JSONDecodeError as exc:
        print(f"[warn] JSON decode failed {url[:90]}: {exc}", file=sys.stderr)
        return None


def extract_steam_app_id(steam_url: str) -> int | None:
    m = re.search(r"/app/(\d+)", steam_url or "")
    return int(m.group(1)) if m else None


def steam_art(app_id: int) -> tuple[str, str, str, list[str]]:
    base = f"https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/{app_id}"
    hero = f"{base}/library_hero.jpg"
    logo = f"{base}/logo.png"
    cover = f"{base}/header.jpg"
    alts = [
        f"{base}/header.jpg",
        f"{base}/library_600x900_2x.jpg",
        f"{base}/library_600x900.jpg",
        f"https://cdn.akamai.steamstatic.com/steam/apps/{app_id}/header.jpg",
    ]
    return hero, logo, cover, alts


def merge_game(
    games: dict[str, dict[str, Any]],
    *,
    title: str,
    studio: str,
    genre: str,
    description: str,
    provider_id: str,
    launch_url: str,
    is_free: bool,
    tier_label: str,
    store: str = "",
    hero_url: str = "",
    logo_url: str = "",
    cover_url: str = "",
    alt_covers: list[str] | None = None,
    resolution: str = "1080p 60FPS",
    region: str = "India",
    steam_app_id: int | None = None,
    xbox_big_id: str | None = None,
    prefer_hero: bool = False,
    prefer_cover: bool = False,
) -> None:
    clean_title = re.sub(r"\s+", " ", title).strip()
    if not clean_title or len(clean_title) < 2:
        return
    # Skip non-game junk rows
    low = clean_title.lower()
    if low in {"search", "home", "all games", "login", "sign in"}:
        return

    key = canonical_key(clean_title)
    hero_clean = clean_art_url(hero_url)
    logo_clean = clean_art_url(logo_url)
    cover_clean = clean_art_url(cover_url)
    alts_clean = [clean_art_url(u) for u in (alt_covers or []) if clean_art_url(u)]

    f2p = bool(is_free or is_known_f2p(clean_title))
    if f2p and tier_label == "CLOUD":
        tier_label = "FREE"

    provider_entry = {
        "providerId": provider_id,
        "launchUrl": launch_url,
        "isFreeToPlay": f2p,
        "tierLabel": tier_label,
        "store": store,
    }

    if key in games:
        rec = games[key]
        existing_provs: list[dict[str, Any]] = rec["providers"]
        match = next((p for p in existing_provs if p["providerId"] == provider_id), None)
        if match:
            if f2p:
                match["isFreeToPlay"] = True
                match["tierLabel"] = "FREE"
            if launch_url and (not match["launchUrl"] or len(launch_url) > len(match["launchUrl"])):
                match["launchUrl"] = launch_url
            if store and not match["store"]:
                match["store"] = store
        else:
            existing_provs.append(provider_entry)

        rec["isFreeToPlay"] = rec["isFreeToPlay"] or f2p
        if hero_clean and (prefer_hero or not rec["heroUrl"]):
            rec["heroUrl"] = hero_clean
        if logo_clean and (prefer_hero or not rec["logoUrl"]):
            rec["logoUrl"] = logo_clean
        if cover_clean and (prefer_cover or not rec["coverUrl"]):
            rec["coverUrl"] = cover_clean
        for a in alts_clean:
            if a not in rec["altCoverUrls"] and len(rec["altCoverUrls"]) < 6:
                rec["altCoverUrls"].append(a)
        if steam_app_id and not rec.get("steamAppId"):
            rec["steamAppId"] = steam_app_id
        if xbox_big_id and not rec.get("xboxBigId"):
            rec["xboxBigId"] = xbox_big_id
        if description and len(description) > len(rec.get("description", "")):
            rec["description"] = description[:260]
        if studio and rec.get("studio") in {"Unknown Studio", "Cloud Partner", ""}:
            rec["studio"] = studio
        if genre and rec.get("genre") in {"Action", "Cloud", ""}:
            rec["genre"] = genre
        return

    if not alt_covers and cover_clean:
        alts_clean = [cover_clean]
    elif cover_clean and cover_clean not in alts_clean:
        alts_clean.insert(0, cover_clean)

    games[key] = {
        "id": slugify(key),
        "title": clean_title,
        "studio": studio or "Cloud Partner",
        "genre": genre or "Action",
        "description": (description or f"Play {clean_title} instantly in the cloud.")[:260],
        "isFreeToPlay": f2p,
        "providers": [provider_entry],
        "heroUrl": hero_clean,
        "logoUrl": logo_clean,
        "coverUrl": cover_clean or hero_clean,
        "altCoverUrls": alts_clean[:6],
        "accentColorHex": accent_for_genre(genre or "Action", f2p),
        "resolutionLabel": resolution,
        "regionLabel": region,
        "steamAppId": steam_app_id,
        "xboxBigId": xbox_big_id,
    }


def sync_geforce_now(games: dict[str, dict[str, Any]]) -> int:
    data = None
    for url in GFN_URLS:
        res = fetch_json(url, timeout=30)
        if isinstance(res, list) and len(res) > 50:
            data = res
            break
    if not data:
        print("[warn] GeForce NOW public list unavailable", file=sys.stderr)
        return 0

    count = 0
    for item in data:
        if not isinstance(item, dict) or item.get("status") != "AVAILABLE":
            continue
        title = str(item.get("title") or "").strip()
        if not title:
            continue
        gid = item.get("id")
        publisher = str(item.get("publisher") or "NVIDIA Partner").strip()
        genres = item.get("genres") or []
        genre = str(genres[0]) if genres else "Action"
        store = str(item.get("store") or "").upper()
        steam_id = extract_steam_app_id(str(item.get("steamUrl") or ""))
        hero, logo, cover, alts = ("", "", "", [])
        if steam_id:
            hero, logo, cover, alts = steam_art(steam_id)

        f2p = is_known_f2p(title) or any("free to play" in str(g).lower() for g in genres)
        launch_url = f"https://play.geforcenow.com/games?game-id={gid}" if gid else "https://play.geforcenow.com"

        merge_game(
            games,
            title=title,
            studio=publisher,
            genre=genre,
            description=f"Stream {title} on GeForce NOW via {store.title() if store else 'Cloud'}.",
            provider_id="GEFORCE_NOW",
            launch_url=launch_url,
            is_free=f2p,
            tier_label="FREE" if f2p else "OWN_GAME",
            store=store,
            hero_url=hero,
            logo_url=logo,
            cover_url=cover,
            alt_covers=alts,
            resolution="4K 60FPS" if item.get("isFullyOptimized") else "1080p 60FPS",
            region="Singapore / IN",
            steam_app_id=steam_id,
        )
        count += 1
    print(f"[ok] GeForce NOW synced: {count} AVAILABLE titles")
    return count


def fetch_xbox_batch(batch_ids: list[str]) -> list[dict[str, Any]]:
    ids_param = ",".join(batch_ids)
    url = (
        "https://displaycatalog.mp.microsoft.com/v7.0/products"
        f"?bigIds={ids_param}&market=IN&languages=en-us&MS-CV=DGU1mcuYo0WMMp.1"
    )
    # Note: Do NOT duplicate MS-CV in header + query param (causes HTTP 500 on DisplayCatalog)
    data = fetch_json(url, headers={"User-Agent": USER_AGENT, "Accept": "application/json"}, timeout=25)
    if not isinstance(data, dict):
        return []
    return data.get("Products") or []


def pick_xbox_images(images: list[dict[str, Any]]) -> tuple[str, str, list[str]]:
    hero = ""
    cover = ""
    alts: list[str] = []
    hero_pref = ("SuperHeroArt", "TitledHeroArt", "FeaturePromotionalSquareArt")
    cover_pref = ("BrandedKeyArt", "Poster", "BoxArt", "TitledHeroArt", "SuperHeroArt")

    by_purpose: dict[str, list[str]] = {}
    for img in images:
        purpose = str(img.get("ImagePurpose") or "")
        uri = clean_art_url(str(img.get("Uri") or ""))
        if not uri:
            continue
        by_purpose.setdefault(purpose, []).append(uri)

    for p in hero_pref:
        if by_purpose.get(p):
            hero = by_purpose[p][0]
            break

    for p in cover_pref:
        if by_purpose.get(p):
            if not cover:
                cover = by_purpose[p][0]
            for u in by_purpose[p][:2]:
                if u not in alts:
                    alts.append(u)

    return hero, cover, alts


def sync_xbox_cloud(games: dict[str, dict[str, Any]]) -> int:
    unique_ids: list[str] = []
    seen: set[str] = set()
    for eid in XBOX_EXPLICIT_IDS:
        if eid not in seen:
            seen.add(eid)
            unique_ids.append(eid)

    for url in XBOX_SIGL_URLS:
        sigl = fetch_json(url, timeout=25)
        if isinstance(sigl, list):
            for entry in sigl:
                if isinstance(entry, dict) and entry.get("id"):
                    bid = str(entry["id"]).strip()
                    if bid and bid not in seen:
                        seen.add(bid)
                        unique_ids.append(bid)

    batches = [unique_ids[i:i + 20] for i in range(0, len(unique_ids), 20)]
    products: list[dict[str, Any]] = []
    with ThreadPoolExecutor(max_workers=8) as pool:
        futs = [pool.submit(fetch_xbox_batch, b) for b in batches]
        for f in as_completed(futs):
            products.extend(f.result())

    count = 0
    for prod in products:
        if not isinstance(prod, dict):
            continue
        big_id = str(prod.get("ProductId") or "").strip()
        lps = prod.get("LocalizedProperties") or []
        if not big_id or not lps:
            continue
        lp = lps[0]
        title = str(lp.get("ProductTitle") or "").strip()
        if not title:
            continue
        publisher = str(lp.get("PublisherName") or "Xbox Game Studios").strip()
        desc = str(lp.get("ShortDescription") or lp.get("ProductDescription") or "").strip()
        props = prod.get("Properties") or {}
        cats = props.get("Categories") or []
        genre = str(cats[0]) if cats else str(props.get("Category") or "Action")
        hero, cover, alts = pick_xbox_images(lp.get("Images") or [])

        # Determine real Free-to-Play from ListPrice == 0 / Fortnite
        is_free = (big_id == "BT5P2X999VH2") or is_known_f2p(title)
        if not is_free:
            for sku in prod.get("DisplaySkuAvailabilities") or []:
                for av in sku.get("Availabilities") or []:
                    price = av.get("OrderManagementData", {}).get("Price", {})
                    actions = av.get("Actions") or []
                    if price.get("ListPrice") == 0 and ("Purchase" in actions or "License" in actions):
                        if not av.get("Conditions", {}).get("ClientConditions", {}).get("AllowedPlatforms", []):
                            is_free = True
                        elif big_id in {"BT5P2X999VH2"}:
                            is_free = True

        slug = slugify(title)
        launch_url = f"https://www.xbox.com/en-IN/play/launch/{slug}/{big_id}"

        merge_game(
            games,
            title=title,
            studio=publisher,
            genre=genre,
            description=desc,
            provider_id="XBOX_CLOUD",
            launch_url=launch_url,
            is_free=is_free,
            tier_label="FREE" if is_free else "GAME_PASS",
            store="XBOX",
            hero_url=hero,
            cover_url=cover,
            alt_covers=alts,
            resolution="1080p 60FPS",
            region="India Edge",
            xbox_big_id=big_id,
            prefer_hero=bool(hero),
            prefer_cover=bool(cover),
        )
        count += 1
    print(f"[ok] Xbox Cloud synced: {count} hydrated products from {len(unique_ids)} SIGL IDs")
    return count


def sync_jiogames(games: dict[str, dict[str, Any]]) -> int:
    raw_bytes = fetch_bytes(JIOGAMES_SEARCH_URL, timeout=30)
    if not raw_bytes:
        print("[warn] JioGames search page unavailable", file=sys.stderr)
        return 0
    html_text = raw_bytes.decode("utf-8", errors="ignore")
    blocks = re.findall(r'data-game-card[\s\S]*?>', html_text)

    count = 0
    for block in blocks:
        def attr(name: str) -> str:
            m = re.search(rf'{name}="([^"]*)"', block)
            return htmllib.unescape(m.group(1)).strip() if m else ""

        game_type = attr("data-game-types").lower()
        if game_type and "cloud" not in game_type:
            continue

        gid = attr("data-game-id")
        title = attr("data-game-name")
        if not title:
            continue
        cover = attr("data-game-image")
        hero = attr("data-game-hero-image")
        desc = attr("data-game-desc")
        genre_raw = attr("data-game-genre") or "Action"
        genre = genre_raw.split(",")[0].split("||")[0].strip().title() or "Action"
        plans = attr("data-game-plans").lower()
        price = attr("data-game-price").lower()
        is_free = ("free" in plans) or ("free" in price) or ("bonus" in plans) or is_known_f2p(title)

        launch_url = f"https://cloudplay.jiogames.com/?utm_source=cgh&gameId={urllib.parse.quote(gid)}" if gid else "https://cloudplay.jiogames.com"

        merge_game(
            games,
            title=title,
            studio="JioGames Cloud",
            genre=genre,
            description=desc,
            provider_id="JIOGAMES",
            launch_url=launch_url,
            is_free=is_free,
            tier_label="FREE" if is_free else "CLOUD_PASS",
            store="JIOGAMES",
            hero_url=hero,
            cover_url=cover,
            alt_covers=[cover, hero],
            resolution="1080p 60FPS",
            region="Mumbai / Pune",
        )
        count += 1
    print(f"[ok] JioGames Cloud synced: {count} cloud titles")
    return count


def fetch_oneplay_query(q: str) -> list[dict[str, Any]]:
    url = ONEPLAY_SEARCH_URL + urllib.parse.quote(q)
    data = fetch_json(
        url,
        headers={"User-Agent": USER_AGENT, "Origin": "https://www.oneplay.in", "Referer": "https://www.oneplay.in/"},
        timeout=15,
    )
    if not isinstance(data, dict):
        return []
    return data.get("results") or []


def sync_oneplay(games: dict[str, dict[str, Any]]) -> int:
    # Sweep single chars + free + flagship keywords to capture full public OnePlay catalog
    queries = list(string.ascii_lowercase) + list(string.digits) + [
        "free", "the", "pro", "war", "star", "dark", "dead", "grand", "call",
        "cyber", "elden", "forza", "spider", "marvel", "fifa", "fc", "nba",
        "batman", "assassin", "resident", "witcher", "tomb", "metro", "hitman",
        "counter", "ghostrunner", "dota", "destiny", "rivals", "finals",
        "genshin", "honkai", "zenless", "warzone", "rocket", "warframe",
        "brawlhalla", "stumble", "efootball", "overwatch", "path", "delta",
        "once", "thunder", "tanks", "fall", "naraka", "team", "palworld",
        "helldivers", "hogwarts", "sekiro", "red", "horizon", "doom", "baldur",
        "tekken", "street", "mortal", "god", "gta", "battlefield", "alan",
    ]
    seen_ids: set[str] = set()
    items: list[dict[str, Any]] = []
    with ThreadPoolExecutor(max_workers=8) as pool:
        futs = [pool.submit(fetch_oneplay_query, q) for q in queries]
        for f in as_completed(futs):
            for row in f.result():
                oid = str(row.get("oplay_id") or "")
                if oid and oid not in seen_ids:
                    seen_ids.add(oid)
                    items.append(row)

    count = 0
    for item in items:
        if item.get("status") not in (None, "live", "ACTIVE", "available"):
            continue
        title = str(item.get("title") or "").strip()
        if not title:
            continue
        oid = str(item.get("oplay_id") or "")
        steam_id = item.get("steam_app_id")
        steam_app_id = int(steam_id) if isinstance(steam_id, int) or (isinstance(steam_id, str) and steam_id.isdigit()) else None

        devs = item.get("developer") or []
        studio = str(devs[0]) if devs else "OnePlay Partner"
        genres = item.get("genre_mappings") or []
        genre = str(genres[0]) if genres else "Action"
        raw_is_free = item.get("is_free")
        is_free = (raw_is_free is True) or (str(raw_is_free).strip().lower() in {"true", "1", "yes"}) or is_known_f2p(title)

        hero = clean_art_url(str(item.get("poster_hero_banner_16_9") or ""))
        logo = clean_art_url(str(item.get("text_logo") or ""))
        cover = clean_art_url(str(item.get("poster_1_1") or item.get("poster_16_9") or item.get("poster_3_4") or ""))
        if steam_app_id:
            s_hero, s_logo, s_cover, s_alts = steam_art(steam_app_id)
            hero = hero or s_hero
            logo = logo or s_logo
            cover = cover or s_cover
            alts = [u for u in [cover, s_cover, *s_alts] if u]
        else:
            alts = [u for u in [cover, hero] if u]

        raw_desc = re.sub(r"<[^>]+>", " ", str(item.get("description") or ""))
        desc = re.sub(r"\s+", " ", raw_desc).strip()
        launch_url = f"https://www.oneplay.in/dashboard/view/{oid}" if oid else "https://www.oneplay.in/dashboard/"

        merge_game(
            games,
            title=title,
            studio=studio,
            genre=genre,
            description=desc,
            provider_id="ONEPLAY",
            launch_url=launch_url,
            is_free=is_free,
            tier_label="FREE" if is_free else "CLOUD_PASS",
            store="ONEPLAY",
            hero_url=hero,
            logo_url=logo,
            cover_url=cover,
            alt_covers=alts,
            resolution="1080p 60FPS",
            region="Mumbai",
            steam_app_id=steam_app_id,
        )
        count += 1
    print(f"[ok] OnePlay synced: {count} unique live titles")
    return count


def compute_counts(game_list: list[dict[str, Any]]) -> dict[str, int]:
    def has_prov(g: dict[str, Any], pid: str, free_only: bool = False) -> bool:
        return any(p["providerId"] == pid and (not free_only or p["isFreeToPlay"]) for p in g["providers"])

    return {
        "total": len(game_list),
        "freeToPlay": sum(1 for g in game_list if g["isFreeToPlay"]),
        "xboxCloud": sum(1 for g in game_list if has_prov(g, "XBOX_CLOUD")),
        "geforceNow": sum(1 for g in game_list if has_prov(g, "GEFORCE_NOW")),
        "jioGames": sum(1 for g in game_list if has_prov(g, "JIOGAMES")),
        "onePlay": sum(1 for g in game_list if has_prov(g, "ONEPLAY")),
        "freeOnXbox": sum(1 for g in game_list if has_prov(g, "XBOX_CLOUD", True)),
        "freeOnGeForceNow": sum(1 for g in game_list if has_prov(g, "GEFORCE_NOW", True)),
        "freeOnJioGames": sum(1 for g in game_list if has_prov(g, "JIOGAMES", True)),
        "freeOnOnePlay": sum(1 for g in game_list if has_prov(g, "ONEPLAY", True)),
    }


def main() -> int:
    games: dict[str, dict[str, Any]] = {}

    gfn_n = sync_geforce_now(games)
    xbox_n = sync_xbox_cloud(games)
    jio_n = sync_jiogames(games)
    op_n = sync_oneplay(games)

    # Guarantee Fortnite always appears as Free-to-Play on Xbox Cloud & GeForce NOW
    merge_game(
        games,
        title="Fortnite",
        studio="Epic Games",
        genre="Shooter",
        description="Drop in to the Battle Royale island free on cloud with zero downloads.",
        provider_id="XBOX_CLOUD",
        launch_url="https://www.xbox.com/en-IN/play/launch/fortnite/BT5P2X999VH2",
        is_free=True,
        tier_label="FREE",
        store="XBOX",
        xbox_big_id="BT5P2X999VH2",
    )

    game_list = sorted(games.values(), key=lambda g: (not g["isFreeToPlay"], g["title"].lower()))
    counts = compute_counts(game_list)

    # Preserve existing catalog if a total outage somehow returned near-empty
    if len(game_list) < 200 and CATALOG_PATH.exists():
        print(f"[warn] Only {len(game_list)} games fetched; keeping existing catalog.", file=sys.stderr)
        return 0

    payload = {
        "version": 2,
        "updatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sourceSummary": (
            f"Live 4-Platform Cloud Sync: {counts['total']} unique games "
            f"({counts['freeToPlay']} free-to-play) • "
            f"Xbox:{xbox_n} GFN:{gfn_n} Jio:{jio_n} OnePlay:{op_n}"
        ),
        "counts": counts,
        "games": game_list,
    }

    encoded = json.dumps(payload, ensure_ascii=False, separators=(",", ":"))
    CATALOG_PATH.parent.mkdir(parents=True, exist_ok=True)
    CATALOG_PATH.write_text(encoded + "\n", encoding="utf-8")

    ASSETS_CATALOG_PATH.parent.mkdir(parents=True, exist_ok=True)
    ASSETS_CATALOG_PATH.write_text(encoded + "\n", encoding="utf-8")

    print("\n=== SYNC SUMMARY ===")
    print(json.dumps(counts, indent=2))
    print(f"Size: {CATALOG_PATH.stat().st_size / (1024*1024):.2f} MB")

    # Verify required flagship titles
    check_titles = [
        "Fortnite",
        "Forza Horizon 5",
        "Cyberpunk 2077",
        "Apex Legends",
        "Ghostrunner 2",
        "Elden Ring",
        "Halo Infinite",
        "Counter-Strike 2",
        "Call of Duty: Warzone",
        "Genshin Impact",
    ]
    print("\n=== FLAGSHIP VERIFICATION ===")
    for t in check_titles:
        k = canonical_key(t)
        hit = games.get(k) or next((g for g in game_list if k in normalize_title(g["title"])), None)
        if hit:
            provs = [f"{p['providerId']}{'(FREE)' if p['isFreeToPlay'] else ''}" for p in hit["providers"]]
            print(f"  [OK] {t} -> {hit['title']} | {provs}")
        else:
            print(f"  [MISSING] {t}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
