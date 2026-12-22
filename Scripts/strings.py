"""iOS 문구(Localizable.xcstrings)를 모듈별 strings.xml 7벌로 바꾼다.

    python3 Scripts/strings.py

옮길 문구와 안드로이드 이름은 Scripts/strings.json 에 적는다. 이름은 앱 전체에서 겹치면 덮어쓰이므로 모듈마다 접두사를 붙인다.
번역이 빠졌거나 검토 전이면 아무 파일도 쓰지 않고 멈춘다. 번역은 iOS 에서 고치고 이 스크립트를 다시 돌린다.
"""

import json
import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parent.parent
IOS = ROOT.parent / "iOS"
SOURCE = "ko"
# 기본 리소스(values)는 영어다. 지원하지 않는 언어의 기기에서 영어로 보인다.
FOLDERS = {
    "en": "values",
    "ko": "values-ko",
    "es": "values-es",
    "pt": "values-pt",
    "fr": "values-fr",
    "zh-Hans": "values-b+zh+Hans",
    "zh-Hant": "values-b+zh+Hant",
}
# 안드로이드가 언어마다 요구하는 복수 형태. es·pt·fr 의 many 는 백만 단위에만 쓰여 iOS 에 없으면 other 를 쓴다.
QUANTITIES = {"en": ["one", "other"], **dict.fromkeys(["es", "pt", "fr"], ["one", "many", "other"])}
PLACEHOLDER = re.compile(r"%(?:(\d+)\$)?(lld|@)|%%|%")


def to_android(text):
    """%@ 와 %lld 를 순서가 있는 %1$s, %1$d 로 바꾸고 안드로이드에서 뜻이 있는 글자를 막는다."""
    has_arguments = re.search(r"%(?:\d+\$)?(?:lld|@)", text) is not None
    count = 0

    def replace(match):
        nonlocal count
        if match[2] is None:
            if has_arguments and match[0] == "%":
                raise ValueError(f"모르는 변수가 있습니다: {text}")
            return match[0]
        count += 1
        return f"%{match[1] or count}${'d' if match[2] == 'lld' else 's'}"

    text = PLACEHOLDER.sub(replace, text)
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if text[:1] in ("@", "?"):
        text = "\\" + text
    # 앞뒤 공백과 이어진 공백은 따옴표로 감싸야 남는다.
    if text != " ".join(text.split(" ")).strip() or "  " in text:
        text = f'"{text}"'
    return escape(text)


def unit(node):
    if node.get("stringUnit", {}).get("state") != "translated":
        raise ValueError("번역이 없거나 검토 전입니다")
    return to_android(node["stringUnit"]["value"])


def render(name, key, entry, language):
    localization = entry.get("localizations", {}).get(language)
    if localization is None:
        if language != SOURCE:
            raise ValueError("번역이 없습니다")
        return f'    <string name="{name}">{to_android(key)}</string>'
    if "substitutions" in localization:
        raise ValueError("substitutions 는 지원하지 않습니다")
    if "variations" not in localization:
        return f'    <string name="{name}">{unit(localization)}</string>'
    plural = localization["variations"]["plural"]
    items = [
        f'        <item quantity="{quantity}">{unit(plural.get(quantity, plural["other"]))}</item>'
        for quantity in QUANTITIES.get(language, ["other"])
    ]
    return "\n".join([f'    <plurals name="{name}">', *items, "    </plurals>"])


def main():
    modules = json.loads((ROOT / "Scripts/strings.json").read_text())
    outputs, errors = {}, []
    for module, config in modules.items():
        catalog = json.loads((IOS / config["catalog"] / "Resources/Localizable.xcstrings").read_text())["strings"]
        # 한 언어라도 단수·복수가 나뉘면 모든 언어를 plurals 로 써야 같은 이름으로 읽을 수 있다.
        for language, folder in FOLDERS.items():
            lines = []
            for name, key in config["strings"].items():
                try:
                    entry = catalog[key]
                    plural = any("variations" in value for value in entry.get("localizations", {}).values())
                    line = render(name, key, entry, language)
                    if plural and "<plurals" not in line:
                        value = re.search(r">(.*)</string>", line, re.S)[1]
                        items = "\n".join(
                            f'        <item quantity="{quantity}">{value}</item>'
                            for quantity in QUANTITIES.get(language, ["other"])
                        )
                        line = f'    <plurals name="{name}">\n{items}\n    </plurals>'
                    lines.append(line)
                except KeyError:
                    errors.append(f"{module} {name}: iOS 에 없는 문구입니다: {key}")
                except ValueError as error:
                    errors.append(f"{module} {name} ({language}): {error}")
            body = "\n".join(lines)
            outputs[ROOT / module / "src/main/res" / folder / "strings.xml"] = (
                '<?xml version="1.0" encoding="utf-8"?>\n'
                "<!-- Scripts/strings.py 가 만든다. 직접 고치지 않는다. -->\n"
                f"<resources>\n{body}\n</resources>\n"
            )
    if errors:
        sys.exit("\n".join(dict.fromkeys(errors)))
    for path, content in outputs.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content)
    print(f"{len(outputs)}개 파일을 썼습니다.")


if __name__ == "__main__":
    main()
