import tempfile
import unittest
from pathlib import Path

from import_exercises import ImportErrorMessage, normalize_manifest


def example_exercise(frame_path: str = "assets/sample/frame.svg") -> dict:
    return {
        "id": "exercise-sample",
        "slug": "sample",
        "name": "Sample",
        "exerciseType": "weight_reps",
        "equipment": "Barbell",
        "primaryMuscle": "Chest",
        "secondaryMuscles": ["Triceps"],
        "frames": [
            {
                "index": index,
                "path": frame_path,
                "width": 512,
                "height": 512,
                "format": "svg",
            }
            for index in (1, 2, 3)
        ],
    }


class NormalizeManifestTests(unittest.TestCase):
    def test_maps_real_source_fields_without_inventing_instructions(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            package_root = Path(temp) / "packages" / "workout-guide"
            asset = package_root / "assets" / "sample" / "frame.svg"
            asset.parent.mkdir(parents=True)
            asset.write_text("<svg/>", encoding="utf-8")

            rows, uploads = normalize_manifest([example_exercise()], package_root)

        self.assertEqual(rows[0]["primary_muscles"], ["Chest"])
        self.assertEqual(rows[0]["secondary_muscles"], ["Triceps"])
        self.assertEqual(rows[0]["category"], "weight_reps")
        self.assertEqual(rows[0]["instructions"], [])
        self.assertEqual(
            rows[0]["frame_paths"],
            ["exercises/sample/1.svg", "exercises/sample/2.svg", "exercises/sample/3.svg"],
        )
        self.assertEqual(len(uploads), 3)

    def test_rejects_frame_paths_outside_package(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            package_root = Path(temp) / "packages" / "workout-guide"
            with self.assertRaisesRegex(ImportErrorMessage, "escapes"):
                normalize_manifest(
                    [example_exercise("../../outside.svg")],
                    package_root,
                )


if __name__ == "__main__":
    unittest.main()
