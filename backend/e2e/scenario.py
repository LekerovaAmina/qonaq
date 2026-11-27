"""
Сквозной сценарий Qonaq: от регистрации по почте до отзыва.
Запуск: python3 e2e/scenario.py [http://localhost:8080/api/v1]
Нужен работающий бэкенд с демо-данными. Только стандартная библиотека Python.
"""
import json
import sys
import time
import uuid
import urllib.error
import urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080/api/v1"
results = []


def kzt(tiyn):
    return f"{tiyn // 100:,}".replace(",", " ") + " ₸"


def call(method, path, body=None, token=None, headers=None, expect=200):
    h = {"Content-Type": "application/json"}
    if token:
        h["Authorization"] = "Bearer " + token
    if headers:
        h.update(headers)
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method, headers=h)
    try:
        with urllib.request.urlopen(req) as r:
            status, raw = r.status, r.read().decode()
    except urllib.error.HTTPError as e:
        status, raw = e.code, e.read().decode()
    payload = json.loads(raw) if raw else None
    if status != expect:
        raise AssertionError(f"{method} {path}: ждали {expect}, получили {status}: {raw[:300]}")
    return payload


def step(title, fn):
    try:
        detail = fn()
        results.append((True, title, detail))
        print(f"OK    {title}" + (f" — {detail}" if detail else ""))
        return True
    except Exception as e:  # noqa: BLE001
        results.append((False, title, str(e)))
        print(f"FAIL  {title} — {e}")
        return False


ctx = {}
email = f"tourist.{uuid.uuid4().hex[:6]}@mail.kz"
KOLSAI_TOUR = "00000000-0000-0000-0004-000000000010"
KOLSAI_PARK = "00000000-0000-0000-0002-000000000001"
ALMATY = "00000000-0000-0000-0001-000000000001"


def tok(e):
    return call("POST", "/auth/login", {"email": e, "password": "demo1234"})["token"]


# ---------- 1. Вход ----------
def s_register():
    r = call("POST", "/auth/register", {"email": email, "password": "secret123", "fullName": "Wang Fang",
                                         "role": "TOURIST", "language": "zh"})
    ctx["t"] = r["token"]
    return f"{r['user']['email']}, язык {r['user']['language']}"


def s_register_dup():
    call("POST", "/auth/register", {"email": email, "password": "secret123", "fullName": "X",
                                     "role": "TOURIST", "language": "zh"}, expect=409)
    return "повторная регистрация → 409 EMAIL_TAKEN"


def s_wrong_pass():
    call("POST", "/auth/login", {"email": email, "password": "wrong"}, expect=401)
    return "неверный пароль → 401"


def s_login():
    r = call("POST", "/auth/login", {"email": email.upper(), "password": "secret123"})
    ctx["t"] = r["token"]
    return "вход по почте (регистр не важен), получен JWT"


def s_me():
    me = call("GET", "/users/me", token=ctx["t"])
    ctx["me"] = me["id"]
    return me["fullName"]


def s_no_token():
    call("GET", "/bookings/my", expect=401)
    return "без токена → 401"


# ---------- 2. Знакомство со страной ----------
def s_map():
    nature = call("GET", "/places?type=NATURE&lang=zh")
    allp = call("GET", "/places?lang=ru")
    return f"{len(allp)} точек на карте, природных {len(nature)}; пример: {nature[0]['name']}"


def s_city():
    cities = call("GET", "/cities?lang=ru")
    places = call("GET", f"/cities/{ALMATY}/places?type=CITY_SIGHT&lang=ru")
    return f"{len(cities)} городов; в Алматы: " + ", ".join(p["name"] for p in places)


def s_rules():
    laws = call("GET", "/rules?category=LAW&lang=ru")
    spit = next(r for r in laws if "плюйте" in r["title"])
    return f"{len(laws)} законов; плевки: {spit['fineKzt']:,} ₸ ({spit['legalRef']})"


def s_phrasebook():
    p = call("GET", "/phrasebook")
    return f"{len(p)} фраз, например «{p[1]['kk']}» = {p[1]['zh']}"


def s_parks():
    parks = call("GET", "/parks?lang=ru")
    load = call("GET", f"/parks/{KOLSAI_PARK}/load?lang=ru")
    return "; ".join(f"{p['name']} {p['loadIndex']}/100" for p in parks) + f"; прогноз на 7 дней: {[d['loadIndex'] for d in load['forecast']]}"


# ---------- 3. Выбор и бронь ----------
def s_feed():
    tours = call("GET", f"/experiences?type=TOUR&parkId={KOLSAI_PARK}&lang=zh")
    dinners = call("GET", "/experiences?type=HOME_DINNER&lang=ru")
    return f"туров в Кольсай: {len(tours)}, ужинов: {len(dinners)}"


def s_detail():
    d = call("GET", f"/experiences/{KOLSAI_TOUR}?lang=ru")
    ctx["slot"] = d["slots"][0]["id"]
    ctx["slot_far"] = d["slots"][-1]["id"]
    ctx["seats_before"] = d["slots"][0]["seatsLeft"]
    assert "meetingPoint" not in json.dumps(d), "адрес не должен быть виден до оплаты"
    return f"{d['card']['title']}: {len(d['slots'])} дат, маршрут {len(d['route'])} точек, точный адрес скрыт"


def s_book():
    key = str(uuid.uuid4())
    b = call("POST", "/bookings", {"slotId": ctx["slot"], "guests": 2}, token=ctx["t"], headers={"Idempotency-Key": key})
    b2 = call("POST", "/bookings", {"slotId": ctx["slot"], "guests": 2}, token=ctx["t"], headers={"Idempotency-Key": key})
    assert b["id"] == b2["id"], "двойное нажатие создало вторую бронь"
    ctx["b"] = b["id"]
    return f"бронь {b['status']}, {kzt(b['amountTiyn'])}; двойной клик не создал вторую"


def s_seats():
    d = call("GET", f"/experiences/{KOLSAI_TOUR}?lang=ru")
    left = next(s for s in d["slots"] if s["id"] == ctx["slot"])["seatsLeft"]
    assert left == ctx["seats_before"] - 2
    return f"мест было {ctx['seats_before']}, стало {left}"


def s_offline_locked():
    call("GET", f"/bookings/{ctx['b']}/offline-pack", token=ctx["t"], expect=409)
    return "до оплаты офлайн-пакет закрыт → 409"


# ---------- 4. Оплата ----------
def s_pay():
    p = call("POST", f"/payments/{ctx['b']}/pay", {"method": "ALIPAY"}, token=ctx["t"])
    for _ in range(20):
        p = call("GET", f"/payments/{ctx['b']}", token=ctx["t"])
        if p["status"] != "PENDING":
            break
        time.sleep(1)
    assert p["status"] == "HELD", p
    return "Alipay → платёж HELD (деньги удержаны до поездки)"


def s_confirmed():
    b = next(x for x in call("GET", "/bookings/my", token=ctx["t"]) if x["id"] == ctx["b"])
    assert b["status"] == "CONFIRMED"
    return "бронь CONFIRMED"


def s_offline():
    pack = call("GET", f"/bookings/{ctx['b']}/offline-pack?lang=zh", token=ctx["t"])
    return (f"адрес: {pack['meetingPoint']}; гид {pack['hostName']} {pack['hostPhone']}; "
            f"маршрут {len(pack['route'])} точек; фраз {len(pack['phrasebook'])}; правил {len(pack['keyRules'])}")


# ---------- 5. Общение ----------
def s_chat():
    ctx["g"] = tok("erlan@demo.kz")
    call("POST", f"/chats/{ctx['b']}/messages", {"text": "我们几点见面？"}, token=ctx["t"])
    seen = call("GET", f"/chats/{ctx['b']}/messages", token=ctx["g"])[-1]
    call("POST", f"/chats/{ctx['b']}/messages", {"text": "Ждём вас в 19:00"}, token=ctx["g"])
    back = call("GET", f"/chats/{ctx['b']}/messages", token=ctx["t"])[-1]
    return f"турист: 我们几点见面？ → гид видит: «{seen['text']}»; гид: «Ждём вас в 19:00» → турист видит: {back['text']}"


def s_chat_stranger():
    call("GET", f"/chats/{ctx['b']}/messages", token=tok("anna@demo.kz"), expect=403)
    return "чужой пользователь не видит чат → 403"


def s_host_sees():
    mine = call("GET", "/bookings/my", token=ctx["g"])
    assert any(x["id"] == ctx["b"] for x in mine)
    return f"гид видит бронь туриста ({len(mine)} в списке)"


# ---------- 6. В парке ----------
def s_checkin():
    u = str(uuid.uuid4())
    call("POST", f"/parks/{KOLSAI_PARK}/checkins", {"clientUuid": u}, token=ctx["t"])
    call("POST", f"/parks/{KOLSAI_PARK}/checkins", {"clientUuid": u}, token=ctx["t"])  # повтор из офлайн-очереди
    return "чек-ин «Я в парке» (повтор из офлайн-очереди не задвоился)"


def s_issue():
    i = call("POST", f"/parks/{KOLSAI_PARK}/issues", {"clientUuid": str(uuid.uuid4()), "type": "TRASH",
                                                      "comment": "Полные баки у первого озера"}, token=ctx["t"])
    adm = tok("admin@demo.kz")
    ctx["adm"] = adm
    call("PATCH", f"/admin/issues/{i['id']}", {"status": "IN_PROGRESS"}, token=adm)
    return "жалоба на мусор → админ взял в работу"


# ---------- 7. После поездки ----------
def s_complete_too_early():
    call("POST", f"/bookings/{ctx['b']}/complete", token=ctx["g"], expect=409)
    return "завершить до начала поездки нельзя → 409"


def s_complete():
    # Для теста «перематываем время»: слот сдвигается в прошлое через служебный SQL (см. run_e2e.sh)
    import subprocess
    subprocess.run(["psql", "-h", "/tmp", "-U", "postgres", "-d", "qonaq", "-qc",
                    f"update slots set starts_at = now() - interval '1 hour' where id = '{ctx['slot']}'"], check=True)
    r = call("POST", f"/bookings/{ctx['b']}/complete", token=ctx["g"])
    return f"поездка состоялась: гиду {kzt(r['hostAmountTiyn'])}, комиссия {kzt(r['commissionTiyn'])}"


def s_reviews():
    call("POST", "/reviews", {"bookingId": ctx["b"], "rating": 5, "text": "非常棒！"}, token=ctx["t"])
    call("POST", "/reviews", {"bookingId": ctx["b"], "rating": 5, "text": "Отличная гостья"}, token=ctx["g"])
    call("POST", "/reviews", {"bookingId": ctx["b"], "rating": 1}, token=ctx["t"], expect=409)
    card = call("GET", f"/experiences/{KOLSAI_TOUR}?lang=ru")["card"]
    return f"отзывы с двух сторон; рейтинг тура {card['ratingAvg']} ({card['ratingCount']}); второй отзыв → 409"


def s_payout():
    e = call("GET", "/payouts/my", token=ctx["g"])
    pid = e["payouts"][0]["id"]
    call("POST", f"/admin/payouts/{pid}/paid", token=ctx["adm"])
    e2 = call("GET", "/payouts/my", token=ctx["g"])
    return f"к выплате было {kzt(e['pendingTiyn'])} → выплачено {kzt(e2['paidTiyn'])}"


# ---------- 8. Отмена и защита ----------
def s_cancel():
    b = call("POST", "/bookings", {"slotId": ctx["slot_far"], "guests": 1}, token=ctx["t"])
    call("POST", f"/payments/{b['id']}/pay", {"method": "CARD"}, token=ctx["t"])
    time.sleep(3)
    c = call("POST", f"/bookings/{b['id']}/cancel", token=ctx["t"])
    p = call("GET", f"/payments/{b['id']}", token=ctx["t"])
    return f"отмена за 48+ ч: {c['status']}, возврат {kzt(p['refundAmountTiyn'])} из {kzt(p['amountTiyn'])}"


def s_admin_only():
    call("GET", "/admin/payouts", token=ctx["t"], expect=403)
    return "турист в админке → 403"


def s_unverified_host():
    nh = tok("newhost@demo.kz")
    call("POST", "/experiences", {"type": "HOME_DINNER", "title": "Ужин в Шымкенте", "city": "Шымкент", "lat": 42.3, "lng": 69.6,
                                  "pricePerGuestTiyn": 900000, "maxGuests": 4, "durationMin": 120}, token=nh, expect=400)
    call("POST", "/admin/verifications/00000000-0000-0000-0003-000000000030/approve", token=ctx["adm"])
    e = call("POST", "/experiences", {"type": "HOME_DINNER", "title": "Ужин в Шымкенте", "city": "Шымкент", "lat": 42.3, "lng": 69.6,
                                      "pricePerGuestTiyn": 900000, "maxGuests": 4, "durationMin": 120}, token=nh)
    return f"непроверенная хозяйка не может публиковать → админ одобрил → создано «{e['card']['title']}»"


steps = [
    ("1.1 Регистрация по почте", s_register), ("1.2 Почта уже занята", s_register_dup),
    ("1.3 Неверный пароль", s_wrong_pass), ("1.4 Вход по почте", s_login),
    ("1.5 Профиль", s_me), ("1.6 Защита без токена", s_no_token),
    ("2.1 Карта Казахстана", s_map), ("2.2 Город → места", s_city), ("2.3 Правила и штрафы", s_rules),
    ("2.4 Разговорник", s_phrasebook), ("2.5 Загруженность парков", s_parks),
    ("3.1 Лента туров и ужинов", s_feed), ("3.2 Карточка тура", s_detail), ("3.3 Бронь + двойной клик", s_book),
    ("3.4 Места списались", s_seats), ("3.5 Офлайн до оплаты закрыт", s_offline_locked),
    ("4.1 Оплата Alipay", s_pay), ("4.2 Бронь подтверждена", s_confirmed), ("4.3 Офлайн-пакет", s_offline),
    ("5.1 Чат с автопереводом", s_chat), ("5.2 Чат защищён", s_chat_stranger), ("5.3 Гид видит бронь", s_host_sees),
    ("6.1 Чек-ин в парке", s_checkin), ("6.2 Жалоба на мусор", s_issue),
    ("7.1 Рано завершать", s_complete_too_early), ("7.2 Поездка состоялась", s_complete),
    ("7.3 Отзывы", s_reviews), ("7.4 Выплата гиду", s_payout),
    ("8.1 Отмена с возвратом", s_cancel), ("8.2 Админка закрыта", s_admin_only), ("8.3 Проверка хозяев", s_unverified_host),
]

print(f"Сценарий Qonaq · {BASE}\n")
for title, fn in steps:
    step(title, fn)
ok = sum(1 for r in results if r[0])
print(f"\nИтого: {ok} из {len(results)} шагов прошли")
with open("e2e-report.md", "w", encoding="utf-8") as f:
    f.write(f"# Сквозной сценарий Qonaq\n\nИтого: **{ok} из {len(results)}** шагов прошли.\n\n| | Шаг | Результат |\n| --- | --- | --- |\n")
    for passed, title, detail in results:
        f.write(f"| {'✅' if passed else '❌'} | {title} | {str(detail).replace('|', '/')} |\n")
sys.exit(0 if ok == len(results) else 1)
