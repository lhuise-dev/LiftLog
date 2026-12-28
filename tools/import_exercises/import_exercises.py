#!/usr/bin/env python3
"""Import the workout-guide catalog and its SVG frames into Supabase."""

from __future__ import annotations

import argparse
import concurrent.futures
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any

EXPECTED_EXERCISES = 302
EXPECTED_FRAMES_PER_EXERCISE = 3
BUCKET = "exercise-media"
AVATAR_BUCKET = "avatars"
USER_AGENT = "LiftLog-exercise-import/1.0"


class ImportErrorMessage(Exception):
    """An actionable import or source-data error."""


def read_manifest(repo_root: Path) -> tuple[list[dict[str, Any]], Path]:
    package_root = repo_root / "packages" / "workout-guide"
    manifest_path = package_root / "manifest.json"
    if not manifest_path.is_file():
        raise ImportErrorMessage(
            f"Manifest not found: {manifest_path}. Pass the root of a local "
            "workout-guide clone with --repo."
        )

    try:
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise ImportErrorMessage(f"Cannot read {manifest_path}: {exc}") from exc

    if not isinstance(manifest, list):
        raise ImportErrorMessage("The manifest root must be a JSON array.")
    return manifest, package_root


def normalize_manifest(
    exercises: list[dict[str, Any]], package_root: Path
) -> tuple[list[dict[str, Any]], list[tuple[Path, str]]]:
    slugs: set[str] = set()
    rows: list[dict[str, Any]] = []
    uploads: list[tuple[Path, str]] = []

    for exercise in exercises:
        for key in ("slug", "name", "equipment", "exerciseType", "primaryMuscle", "frames"):
            if key not in exercise:
                raise ImportErrorMessage(
                    f"Exercise entry is missing required manifest field {key!r}."
                )
        slug = exercise["slug"]
        if not isinstance(slug, str) or not slug or "/" in slug or "\\" in slug:
            raise ImportErrorMessage(f"Invalid exercise slug: {slug!r}.")
        if slug in slugs:
            raise ImportErrorMessage(f"Duplicate exercise slug: {slug}.")
        slugs.add(slug)

        frames = exercise["frames"]
        if not isinstance(frames, list) or len(frames) != EXPECTED_FRAMES_PER_EXERCISE:
            raise ImportErrorMessage(
                f"{slug}: expected {EXPECTED_FRAMES_PER_EXERCISE} frames, "
                f"found {len(frames) if isinstance(frames, list) else 'non-list'}."
            )

        frame_paths: list[str] = []
        frame_indices: set[int] = set()
        for frame in frames:
            for key in ("index", "path", "format", "width", "height"):
                if key not in frame:
                    raise ImportErrorMessage(f"{slug}: frame is missing {key!r}.")
            if frame["format"] != "svg" or frame["width"] != 512 or frame["height"] != 512:
                raise ImportErrorMessage(f"{slug}: frame {frame['index']} is not a 512x512 SVG.")
            if not isinstance(frame["index"], int) or frame["index"] in frame_indices:
                raise ImportErrorMessage(f"{slug}: invalid or duplicate frame index.")
            frame_indices.add(frame["index"])

            relative_path = Path(frame["path"])
            source_path = (package_root / relative_path).resolve()
            if not source_path.is_relative_to(package_root.resolve()):
                raise ImportErrorMessage(f"{slug}: frame path escapes the package directory.")
            if not source_path.is_file():
                raise ImportErrorMessage(f"{slug}: frame asset not found: {source_path}")

            object_path = f"exercises/{slug}/{frame['index']}.svg"
            frame_paths.append(object_path)
            uploads.append((source_path, object_path))

        if frame_indices != {1, 2, 3}:
            raise ImportErrorMessage(f"{slug}: expected frame indices 1, 2, and 3.")

        secondary_muscles = exercise.get("secondaryMuscles", [])
        if not isinstance(secondary_muscles, list):
            raise ImportErrorMessage(f"{slug}: secondaryMuscles must be an array.")

        rows.append(
            {
                "slug": slug,
                "name": exercise["name"],
                "primary_muscles": [exercise["primaryMuscle"]],
                "secondary_muscles": secondary_muscles,
                "equipment": exercise["equipment"],
                # The source manifest has exerciseType but no separate category.
                "category": exercise["exerciseType"],
                # The source manifest does not provide exercise instructions.
                "instructions": [],
                "frame_paths": frame_paths,
            }
        )

    return rows, uploads


def read_avatar_uploads() -> list[tuple[Path, str]]:
    avatar_dir = Path(__file__).resolve().parent / "avatar-presets"
    uploads = []
    for index in range(1, 7):
        filename = f"avatar-{index:02}.svg"
        source_path = avatar_dir / filename
        if not source_path.is_file():
            raise ImportErrorMessage(f"Bundled avatar preset not found: {source_path}")
        uploads.append((source_path, filename))
    return uploads


def request(
    url: str,
    method: str,
    headers: dict[str, str],
    body: bytes | None = None,
) -> None:
    req = urllib.request.Request(url, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=90) as response:
            if not 200 <= response.status < 300:
                raise ImportErrorMessage(f"{method} {url} returned HTTP {response.status}.")
            response.read()
    except urllib.error.HTTPError as exc:
        detail = exc.read().decode("utf-8", errors="replace")
        raise ImportErrorMessage(
            f"{method} {url} returned HTTP {exc.code}: {detail}"
        ) from exc
    except urllib.error.URLError as exc:
        raise ImportErrorMessage(f"{method} {url} failed: {exc.reason}") from exc


def import_catalog(
    base_url: str,
    service_key: str,
    exercise_uploads: list[tuple[Path, str]],
    avatar_uploads: list[tuple[Path, str]],
    rows: list[dict[str, Any]],
) -> None:
    base_url = base_url.rstrip("/")

    def upload_object(bucket: str, item: tuple[Path, str]) -> None:
        source_path, object_path = item
        encoded_bucket = urllib.parse.quote(bucket, safe="")
        encoded_path = urllib.parse.quote(object_path, safe="/")
        request(
            f"{base_url}/storage/v1/object/{encoded_bucket}/{encoded_path}",
            "POST",
            {
                "apikey": service_key,
                "Authorization": f"Bearer {service_key}",
                "Content-Type": "image/svg+xml",
                "x-upsert": "true",
                "User-Agent": USER_AGENT,
            },
            source_path.read_bytes(),
        )

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as executor:
        futures = [
            executor.submit(upload_object, BUCKET, item)
            for item in exercise_uploads
        ] + [
            executor.submit(upload_object, AVATAR_BUCKET, item)
            for item in avatar_uploads
        ]
        for index, future in enumerate(concurrent.futures.as_completed(futures), start=1):
            future.result()
            if index % 100 == 0 or index == len(futures):
                print(f"Uploaded {index}/{len(futures)} media files.")

    for start in range(0, len(rows), 100):
        batch = rows[start : start + 100]
        payload = json.dumps(batch, ensure_ascii=False).encode("utf-8")
        request(
            f"{base_url}/rest/v1/exercises?on_conflict=slug",
            "POST",
            {
                "apikey": service_key,
                "Authorization": f"Bearer {service_key}",
                "Content-Type": "application/json",
                "Prefer": "resolution=merge-duplicates,return=minimal",
                "User-Agent": USER_AGENT,
            },
            payload,
        )
        print(f"Upserted {min(start + len(batch), len(rows))}/{len(rows)} exercises.")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--repo",
        type=Path,
        required=True,
        help="Path to a local clone of https://github.com/bryllim/workout-guide",
    )
    parser.add_argument(
        "--validate-only",
        action="store_true",
        help="Validate manifest and local frame files without contacting Supabase.",
    )
    args = parser.parse_args()

    try:
        manifest, package_root = read_manifest(args.repo.resolve())
        if len(manifest) != EXPECTED_EXERCISES:
            raise ImportErrorMessage(
                f"Expected {EXPECTED_EXERCISES} exercises, found {len(manifest)}."
            )
        rows, uploads = normalize_manifest(manifest, package_root)
        print(f"Validated {len(rows)} exercises and {len(uploads)} SVG frames.")

        if args.validate_only:
            avatar_uploads = read_avatar_uploads()
            print(f"Validated {len(avatar_uploads)} bundled avatar SVGs.")
            return 0

        avatar_uploads = read_avatar_uploads()
        base_url = os.environ.get("SUPABASE_URL", "").strip()
        service_key = os.environ.get("SUPABASE_SERVICE_ROLE_KEY", "").strip()
        if not base_url or not service_key:
            raise ImportErrorMessage(
                "Set SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY in the environment. "
                "Never put the service role key in the Android app or source control."
            )
        import_catalog(base_url, service_key, uploads, avatar_uploads, rows)
    except ImportErrorMessage as exc:
        print(f"Import failed: {exc}", file=sys.stderr)
        return 1

    print("Exercise catalog import completed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
