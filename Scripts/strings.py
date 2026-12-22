"""iOS 문구(Localizable.xcstrings)를 모듈별 strings.xml 7벌로 바꾼다.

    python3 Scripts/strings.py

옮길 문구와 안드로이드 이름은 Scripts/strings.json 에 적는다. 다른 모듈의 문구는
["카탈로그", "문구"] 로 가져온다. iOS 에 없고 안드로이드에만 쓰는 문구는 {"ko": …} 로 7개 언어를 직접 적는다. 이름은 앱 전체에서 겹치면 덮어쓰이므로 모듈마다 접두사를 붙인다.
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


def string(name, value):
    # "5% or less" 의 % 를 Lint 가 변수로 읽지 않게 한다.
    plain = ' formatted="false"' if "%" in value and not re.search(r"%\d+\$", value) else ""
    # 단수·복수를 나눌지는 iOS 번역에서 이미 정했다. "5 / 197 countries" 처럼 나누지 않은 문구를 Lint 가 다시 묻지 않게 한다.
    counted = ' tools:ignore="PluralsCandidate"' if re.search(r"%\d+\$d", value) else ""
    return f'    <string name="{name}"{plain}{counted}>{value}</string>'


def render(name, key, entry, language):
    localization = entry.get("localizations", {}).get(language)
    if localization is None:
        if language != SOURCE:
            raise ValueError("번역이 없습니다")
        return string(name, to_android(key))
    if "substitutions" in localization:
        raise ValueError("substitutions 는 지원하지 않습니다")
    if "variations" not in localization:
        return string(name, unit(localization))
    plural = localization["variations"]["plural"]
    items = [
        f'        <item quantity="{quantity}">{unit(plural.get(quantity, plural["other"]))}</item>'
        for quantity in QUANTITIES.get(language, ["other"])
    ]
    return "\n".join([f'    <plurals name="{name}">', *items, "    </plurals>"])


def load(catalog):
    return json.loads((IOS / catalog / "Resources/Localizable.xcstrings").read_text())["strings"]


def main():
    modules = json.loads((ROOT / "Scripts/strings.json").read_text())
    outputs, errors = {}, []
    for module, config in modules.items():
        catalog = load(config["catalog"])
        # 한 언어라도 단수·복수가 나뉘면 모든 언어를 plurals 로 써야 같은 이름으로 읽을 수 있다.
        for language, folder in FOLDERS.items():
            lines = []
            for name, source in config["strings"].items():
                if isinstance(source, dict):
                    if source.keys() != FOLDERS.keys():
                        errors.append(f"{module} {name}: 7개 언어가 모두 있어야 합니다")
                    else:
                        lines.append(string(name, to_android(source[language])))
                    continue
                key = source if isinstance(source, str) else source[1]
                try:
                    entry = (catalog if isinstance(source, str) else load(source[0]))[key]
                    if entry.get("shouldTranslate") is False:
                        # 고유명사처럼 모든 언어에서 같은 문구. 기본 리소스에만 둔다.
                        if folder == "values":
                            lines.append(f'    <string name="{name}" translatable="false">{to_android(key)}</string>')
                        continue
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
            tools = ' xmlns:tools="http://schemas.android.com/tools"' if "tools:ignore" in body else ""
            outputs[ROOT / module / "src/main/res" / folder / "strings.xml"] = (
                '<?xml version="1.0" encoding="utf-8"?>\n'
                "<!-- Scripts/strings.py 가 만든다. 직접 고치지 않는다. -->\n"
                f"<resources{tools}>\n{body}\n</resources>\n"
            )
    if errors:
        sys.exit("\n".join(dict.fromkeys(errors)))
    for path, content in outputs.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content)
    print(f"{len(outputs)}개 파일을 썼습니다.")


if __name__ == "__main__":
    main()
