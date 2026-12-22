"""스크린샷에 쓸 예시 기도 기록을 만든다. 나라 목록 저장본을 표준 입력으로 받는다.

App Store 스크린샷과 같은 숫자다: 어제까지 23일 연속, 모두 43일 58번, 39개 나라.
"""

import datetime
import json
import random
import sys

today = datetime.date.fromisoformat(sys.argv[1])
codes = sorted(country["iso2"] for country in json.load(sys.stdin)["payload"]["countries"])
rng = random.Random(1)
countries = rng.sample(codes, 39)

# 24일 전은 비워 연속 기록이 23일에서 끊기게 한다.
days = [today - datetime.timedelta(days=n) for n in [*range(1, 24), *range(25, 45)]]
pairs = list(zip(countries, days))
pairs += [(rng.choice(countries), day) for day in days[len(pairs) :]]
while len(pairs) < 58:
    pair = (rng.choice(countries), rng.choice(days))
    if pair not in pairs:
        pairs.append(pair)
json.dump([{"iso2": iso2, "date": day.isoformat()} for iso2, day in pairs], sys.stdout)
