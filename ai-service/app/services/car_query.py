"""Đọc nhu cầu thuê xe trong câu chat và đổi thành bộ lọc của GET /cars (UC-AI01)."""
import re

CAR_TYPES = [
    ("SUV", ["suv", "gầm cao"]),
    ("MPV", ["mpv", "xe gia đình"]),
    ("HATCHBACK", ["hatchback"]),
    ("PICKUP", ["bán tải", "pickup"]),
    ("LUXURY", ["xe sang", "cao cấp", "hạng sang"]),
    ("SEDAN", ["sedan"]),
    ("VAN", ["xe van"]),
]
BRANDS = ["Toyota", "Honda", "Mazda", "Ford", "Kia", "Hyundai", "VinFast", "Mitsubishi",
          "Mercedes", "BMW", "Audi", "Lexus", "Nissan", "Suzuki", "Peugeot"]
# Giá trị là chuỗi xuất hiện trong địa chỉ xe (GET /cars so khớp một phần)
LOCATIONS = [
    ("HCM", ["hồ chí minh", "sài gòn", "tp.hcm", "tphcm", "tp hcm", "hcm"]),
    ("Hà Nội", ["hà nội"]),
    ("Đà Nẵng", ["đà nẵng"]),
    ("Hải Phòng", ["hải phòng"]),
    ("Cần Thơ", ["cần thơ"]),
    ("Nha Trang", ["nha trang"]),
    ("Đà Lạt", ["đà lạt"]),
    ("Huế", ["huế"]),
]
SEAT_SIZES = [4, 5, 7, 8, 9, 16]

_MONEY = r"(\d+(?:[.,]\d+)*)\s*(triệu|tr|k|nghìn|ngàn|đồng|đ|vnd)(?:\s*(rưỡi|\d))?(?!\w)"


def _to_vnd(number: str, unit: str, tail: str | None) -> int:
    if unit in ("đồng", "đ", "vnd"):
        return int(re.sub(r"[.,]", "", number))
    value = float(number.replace(",", "."))
    if unit in ("triệu", "tr"):
        if tail == "rưỡi":
            value += 0.5
        elif tail:
            value += int(tail) / 10  # "1tr5" = 1,5 triệu
        return round(value * 1_000_000)
    return round(value * 1_000)


def _parse_price(msg: str) -> dict:
    found = [(m.start(), _to_vnd(*m.groups())) for m in re.finditer(_MONEY, msg)]
    # "từ 1 đến 2 triệu": số đầu dùng chung đơn vị với số sau
    span = re.search(r"(\d+(?:[.,]\d+)?)\s*(?:-|đến|tới)\s*" + _MONEY, msg)
    if span:
        number, unit, tail = span.group(2), span.group(3), span.group(4)
        return {"min_price": _to_vnd(span.group(1), unit, None), "max_price": _to_vnd(number, unit, tail)}
    if not found:
        return {}
    if len(found) >= 2:
        low, high = sorted(v for _, v in found[:2])
        return {"min_price": low, "max_price": high}
    start, value = found[0]
    before = msg[max(0, start - 20):start]
    if re.search(r"(trên|hơn|ít nhất|từ)\s*$", before):
        return {"min_price": value}
    if re.search(r"(khoảng|tầm|cỡ)\s*$", before):
        return {"min_price": round(value * 0.8), "max_price": round(value * 1.2)}
    return {"max_price": value}  # "dưới 1 triệu", "ngân sách 1 triệu"


def parse_car_query(message: str) -> dict:
    """Trả về tham số cho GET /cars; rỗng nếu câu không nêu tiêu chí nào."""
    msg = message.lower()
    query = _parse_price(msg)

    seats = re.search(r"(\d+)\s*(?:chỗ|cho ngồi)", msg)
    people = re.search(r"(\d+)\s*người", msg)
    if seats:
        n = int(seats.group(1))
        query["seats"] = [4, 5] if n == 4 else [n]  # "xe 4 chỗ" thường gồm cả xe 5 chỗ
    elif people:
        fit = [s for s in SEAT_SIZES if s >= int(people.group(1))]
        if fit:
            query["seats"] = fit

    for value, words in CAR_TYPES:
        if any(re.search(rf"(?<!\w){re.escape(w)}(?!\w)", msg) for w in words):
            query["carType"] = value
            break
    for brand in BRANDS:
        if re.search(rf"(?<!\w){brand.lower()}(?!\w)", msg):
            query["brand"] = brand
            break
    for value, words in LOCATIONS:
        if any(re.search(rf"(?<!\w){re.escape(w)}(?!\w)", msg) for w in words):
            query["location"] = value
            break

    if "số tự động" in msg or "số tđ" in msg:
        query["transmission"] = "AUTOMATIC"
    elif "số sàn" in msg:
        query["transmission"] = "MANUAL"

    if "xe điện" in msg or "chạy điện" in msg:
        query["fuel_type"] = "ELECTRIC"
    elif "hybrid" in msg:
        query["fuel_type"] = "HYBRID"
    elif "máy dầu" in msg or "xe dầu" in msg:
        query["fuel_type"] = "DIESEL"
    return query


def to_suggestions(cars: list, limit: int = 5) -> list[dict]:
    result = []
    for c in cars[:limit]:
        images = c.get("imageUrls") or []
        result.append({
            "id": c["id"],
            "name": f"{c.get('brand', '')} {c.get('model', '')}".strip(),
            "price_per_day": c.get("pricePerDay") or 0,
            "thumbnail": images[0] if images else None,
            "link": f"/cars/{c['id']}",
        })
    return result
