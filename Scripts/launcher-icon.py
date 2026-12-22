"""iOS 앱 아이콘으로 안드로이드 적응형 아이콘의 앞 그림을 만든다. 아이콘이 바뀌었을 때만 돌린다.

    uvx --from pillow python Scripts/launcher-icon.py ../iOS/App/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon-Light.png

기기마다 아이콘을 원·둥근 사각형 등으로 자르므로 108dp 가운데 지름 66dp 원 안에 그림이 모두 들어가야 한다.
"""

import sys
from math import hypot
from pathlib import Path

from PIL import Image, ImageChops

CANVAS = 432  # 108dp, xxxhdpi(4x)
SAFE_RADIUS = 33 * 4
OUT = Path(__file__).parent.parent / "app/src/main/res/drawable-xxxhdpi"

art = Image.open(sys.argv[1]).convert("RGB")
background = art.getpixel((2, 2))
red, green, blue = ImageChops.difference(art, Image.new("RGB", art.size, background)).split()
difference = ImageChops.lighter(ImageChops.lighter(red, green), blue)
# 바탕과 거의 같은 값(압축 흔적)은 바탕으로 본다.
mask = difference.point(lambda value: 0 if value < 14 else 255)

center = art.width / 2
pixels = mask.load()
radius = max(
    hypot(x - center, y - center) for x in range(0, art.width, 2) for y in range(0, art.height, 2) if pixels[x, y]
)
size = int(art.width * SAFE_RADIUS / radius)
offset = (CANVAS - size) // 2

foreground = Image.new("RGB", (CANVAS, CANVAS), background)
foreground.paste(art.resize((size, size), Image.Resampling.LANCZOS), (offset, offset))
foreground.save(OUT / "ic_launcher_foreground.png", optimize=True)

# 테마 아이콘(Android 13 이상)은 투명도만 쓰고 색은 시스템이 입힌다. 흰 길은 비워 둬 모양이 보이게 한다.
shape = difference.point(lambda value: min(255, max(0, value - 40) * 4))
monochrome = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
layer = Image.new("RGBA", art.size, (0, 0, 0, 255))
layer.putalpha(shape)
monochrome.paste(layer.resize((size, size), Image.Resampling.LANCZOS), (offset, offset))
monochrome.save(OUT / "ic_launcher_monochrome.png", optimize=True)
