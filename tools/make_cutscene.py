"""Превращает ролик в кадры и звук для катсцены.

Запуск из корня проекта: python tools/make_cutscene.py путь/к/ролику.mp4 [высота]
Высота по умолчанию 1080. Если мод получается слишком большим, укажите 720.
Нужен ffmpeg.
"""
import pathlib
import subprocess
import sys

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/teromod"

if len(sys.argv) not in (2, 3) or not pathlib.Path(sys.argv[1]).is_file():
    sys.exit(__doc__)
video = sys.argv[1]
height = int(sys.argv[2]) if len(sys.argv) == 3 else 1080
width = height * 16 // 9
frames = ASSETS / "textures/cutscene/backstage"
sound = ASSETS / "sounds/cutscene/backstage.ogg"
frames.mkdir(parents=True, exist_ok=True)
sound.parent.mkdir(parents=True, exist_ok=True)
for old in frames.glob("*.png"):
    old.unlink()

picture = (f"fps=10,scale={width}:{height}:force_original_aspect_ratio=decrease:flags=lanczos,"
           f"pad={width}:{height}:(ow-iw)/2:(oh-ih)/2,split[a][b];"
           "[a]palettegen=stats_mode=single[p];[b][p]paletteuse=new=1")
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", video, "-vf", picture,
                str(frames / "%04d.png")], check=True)
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", video, "-vn",
                "-c:a", "libvorbis", "-q:a", "5", str(sound)], check=True)

files = list(frames.glob("*.png"))
size = sum(f.stat().st_size for f in files) / 1e6
print(f"Готово: {len(files)} кадров ({size:.0f} МБ) и {sound.name}")
