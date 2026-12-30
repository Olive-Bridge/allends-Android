"""Google Play 에 올릴 그림을 만든다: 스크린샷(1080x1920), 대표 그림(1024x500), 앱 아이콘(512x512).

    uvx --from pillow python Scripts/play-store/compose.py

capture.sh 가 찍은 화면에 App Store 스크린샷의 문구와 배경을 입힌다. 구글은 긴 변이 짧은 변의 두 배를 넘는
스크린샷을 받지 않아 App Store 그림을 그대로 쓸 수 없다. 소개 장(00)은 App Store 그림을 9:16 으로 자른다.
글자는 Chrome 으로 그린다. 결과는 ../Product/PlayStoreScreenshots/Store/ 에 App Store 그림처럼 나눠 둔다:
Phone/<언어>/phone_<언어>_00.png, Tablet/<언어>/tablet_<언어>_00.png, FeatureGraphic/feature_<언어>.png, icon.png.
태블릿 그림은 7인치와 10인치 칸에 함께 쓴다.
"""

import html
import json
import subprocess
import tempfile
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
IOS = ROOT.parent / "iOS"
PRODUCT = ROOT.parent / "Product"
APP_STORE = PRODUCT / "AppStoreScreenshots"
RAW = PRODUCT / "PlayStoreScreenshots/Raw"
OUT = PRODUCT / "PlayStoreScreenshots/Store"
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
ICON = IOS / "App/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon-Light.png"

# 스토어 언어: (App Store 폴더, 스튜디오 프로젝트의 언어, 앱 리소스 폴더, 글자를 그릴 언어)
LANGUAGES = {
    "ko-KR": ("ko", "ko", "values-ko", "ko"),
    "en-US": ("en-US", "en", "values", "en"),
    "es-ES": ("es-ES", "es", "values-es", "es"),
    "pt-BR": ("pt-BR", "pt", "values-pt", "pt"),
    "fr-FR": ("fr-FR", "fr", "values-fr", "fr"),
    "zh-CN": ("zh-Hans", "zh", "values-b+zh+Hans", "zh-Hans"),
    "zh-TW": ("zh-Hant", "zht", "values-b+zh+Hant", "zh-Hant"),
}
SCREENS = ["01_today_top", "02_today_bottom", "03_world", "04_myprayer", "05_settings"]

STYLE = """
* { margin: 0; box-sizing: border-box }
html, body { height: 100% }
body { background: linear-gradient(140deg, #dce3f4, #f1ede7); color: #363544; overflow: hidden;
       font-family: 'Helvetica Neue'; word-break: keep-all }
body:lang(ko) { font-family: 'Apple SD Gothic Neo' }
body:lang(zh-Hans) { font-family: 'PingFang SC' }
body:lang(zh-Hant) { font-family: 'PingFang TC' }
.caption { position: absolute; top: 110px; width: 100%; padding: 0 60px; text-align: center; white-space: pre-line }
h1 { font-size: 68px; line-height: 1.25; font-weight: 700 }
.caption p { font-size: 36px; line-height: 1.4; margin-top: 24px; opacity: .75 }
.phone { position: absolute; left: 130px; width: 820px; padding: 18px; background: #23252d; border-radius: 86px;
         box-shadow: 0 24px 60px rgba(40, 45, 80, .28) }
.phone img { display: block; width: 100%; border-radius: 68px }
.tablet { left: 90px; width: 900px; padding: 20px; border-radius: 52px }
.tablet img { border-radius: 34px }
.feature { display: flex; align-items: center; gap: 56px; height: 500px; padding: 0 84px }
.feature img { width: 230px; border-radius: 52px; box-shadow: 0 14px 36px rgba(40, 45, 80, .22) }
.feature h1 { font-size: 46px }
.feature p { font-size: 30px; line-height: 1.4; margin-top: 18px; opacity: .75; white-space: pre-line }
"""


def page(language, body):
    return f'<!doctype html><html lang="{language}"><meta charset="utf-8"><style>{STYLE}</style><body>{body}</body></html>'


def screenshot_page(language, text, image, hanging, tablet=False):
    device, bottom, top = ("phone tablet", 240, 500) if tablet else ("phone", 200, 530)
    if hanging:
        # 화면의 아래쪽(기도제목과 버튼)이 보이게 위를 자른다.
        return page(language, f'<div class="{device}" style="bottom:{bottom}px"><img src="{image.as_uri()}"></div>')
    caption = f'<div class="caption"><h1>{html.escape(text["title"])}</h1><p>{html.escape(text["sub"])}</p></div>'
    return page(language, f'{caption}<div class="{device}" style="top:{top}px"><img src="{image.as_uri()}"></div>')


def feature_page(language, name, tagline):
    line = html.escape(tagline.replace("\n", "" if language.startswith("zh") else " "))
    text = f"<div><h1>{html.escape(name)}</h1><p>{line}</p></div>"
    return page(language, f'<div class="feature"><img src="{ICON.as_uri()}">{text}</div>')


def render(job):
    markup, (width, height), output = job
    with tempfile.TemporaryDirectory() as folder:
        source, shot = Path(folder, "page.html"), Path(folder, "shot.png")
        source.write_text(markup)
        subprocess.run(
            [
                CHROME, "--headless=new", "--hide-scrollbars", "--allow-file-access-from-files",
                f"--user-data-dir={folder}/profile", f"--window-size={width},{height}",
                f"--screenshot={shot}", source.as_uri(),
            ],
            check=True, capture_output=True, timeout=60,
        )
        with Image.open(shot) as image:
            assert image.size == (width, height), (output, image.size)
            image.convert("RGB").save(output, optimize=True)


def app_name(folder):
    strings = ET.parse(ROOT / f"feature/settings/src/main/res/{folder}/strings.xml")
    return strings.find("string[@name='settings_app_name']").text


def main():
    slides = json.loads((APP_STORE / "ProjectJson/screenshot-project.json").read_text())["slides"]
    jobs = []
    for store, (app_store, studio, resources, language) in LANGUAGES.items():
        shots = {device: OUT / device / store for device in ("Phone", "Tablet")}
        for folder in (*shots.values(), OUT / "FeatureGraphic"):
            folder.mkdir(parents=True, exist_ok=True)
        with Image.open(APP_STORE / f"Store/iPhone/{app_store}/iphone63_{app_store}_00.png") as intro:
            height = intro.width * 16 // 9
            top = (intro.height - height) // 2
            crop = intro.convert("RGB").crop((0, top, intro.width, top + height))
            crop = crop.resize((1080, 1920), Image.LANCZOS)
        for device, folder in shots.items():
            name = f"{device.lower()}_{store}"
            crop.save(folder / f"{name}_00.png", optimize=True)
            for index, screen in enumerate(SCREENS):
                text, raw = slides[index]["text"][studio], RAW / device / store / f"{screen}.png"
                markup = screenshot_page(language, text, raw, index == 1, tablet=device == "Tablet")
                jobs.append((markup, (1080, 1920), folder / f"{name}_{index + 1:02}.png"))
        feature = feature_page(language, app_name(resources), slides[0]["text"][studio]["title"])
        jobs.append((feature, (1024, 500), OUT / "FeatureGraphic" / f"feature_{store}.png"))
    with ThreadPoolExecutor(4) as pool:
        list(pool.map(render, jobs))
    with Image.open(ICON) as icon:
        icon.convert("RGBA").resize((512, 512), Image.LANCZOS).save(OUT / "icon.png", optimize=True)
    print(f"{len(jobs) + 2 * len(LANGUAGES) + 1}개 파일을 썼습니다.")


if __name__ == "__main__":
    main()
