import pytest
from fastapi.testclient import TestClient

import app.api.chat as chat_api
from app.services.car_query import parse_car_query
from app.services.emergency import build_emergency_reply
from app.services.llm_service import detect_intent
from main import app

client = TestClient(app)


@pytest.mark.parametrize("message,expected", [
    ("Tìm xe 7 chỗ dưới 1,8 triệu ở Sài Gòn", {"seats": [7], "max_price": 1_800_000, "location": "HCM"}),
    ("xe 4 chỗ số tự động", {"seats": [4, 5], "transmission": "AUTOMATIC"}),
    ("SUV Toyota từ 1 đến 2 triệu", {"carType": "SUV", "brand": "Toyota", "min_price": 1_000_000, "max_price": 2_000_000}),
    ("xe từ 500k đến 1tr5", {"min_price": 500_000, "max_price": 1_500_000}),
    ("xe khoảng 1 triệu", {"min_price": 800_000, "max_price": 1_200_000}),
    ("xe trên 2 triệu", {"min_price": 2_000_000}),
    ("xe dưới 1 triệu rưỡi", {"max_price": 1_500_000}),
    ("xe dưới 800.000đ ở Hà Nội", {"max_price": 800_000, "location": "Hà Nội"}),
    ("nhà tôi 6 người cần xe", {"seats": [7, 8, 9, 16]}),
    ("xe dưới 1 triệu 5", {"max_price": 1_500_000}),
    ("xe dưới 1tr 5", {"max_price": 1_500_000}),
    ("xe từ 1 đến 2 triệu, cọc dưới 500k", {"min_price": 1_000_000, "max_price": 2_000_000}),
    ("xe dưới 1.500k", {"max_price": 1_500_000}),
    ("xe dưới 1tr500k", {"max_price": 1_500_000}),
    ("xe dưới 1tr500", {"max_price": 1_500_000}),
    ("xe dưới 1 triệu 500 nghìn", {"max_price": 1_500_000}),
    ("xe từ 1 triệu 250 đến 2 triệu", {"min_price": 1_250_000, "max_price": 2_000_000}),
    ("xe từ 500k đến 700k", {"min_price": 500_000, "max_price": 700_000}),
    ("có 1tr5 xe nào không", {"max_price": 1_500_000}),
    ("xe từ 1 triệu 5 đến 2 triệu", {"min_price": 1_500_000, "max_price": 2_000_000}),
    ("xe từ 1 triệu đến 1 triệu 5", {"min_price": 1_000_000, "max_price": 1_500_000}),
    ("tìm xe dưới 1 triệu 7 chỗ", {"max_price": 1_000_000, "seats": [7]}),
    ("xe dưới 1 triệu rưỡi", {"max_price": 1_500_000}),
    ("xe từ 500 đến 1 triệu", {"min_price": 500_000, "max_price": 1_000_000}),
    ("xe từ 800 đến 1tr2", {"min_price": 800_000, "max_price": 1_200_000}),
    ("xe từ 500.000 đến 1 triệu", {"min_price": 500_000, "max_price": 1_000_000}),
    ("xe từ 1.500.000 đến 2.000.000đ", {"min_price": 1_500_000, "max_price": 2_000_000}),
    ("xe từ 1.500.000 đến 2 triệu", {"min_price": 1_500_000, "max_price": 2_000_000}),
    ("xe từ 1.500.000 đến 2.000.000", {"min_price": 1_500_000, "max_price": 2_000_000}),
    ("tìm xe 7 chỗ ngày 28.12.2026 - 2 triệu", {"seats": [7], "max_price": 2_000_000}),
    ("tìm xe từ 28/12/2026 đến 2 triệu", {"max_price": 2_000_000}),
    ("xe 1.2.3 triệu", {}),
    ("xe từ 3 đến 2 triệu", {"min_price": 2_000_000, "max_price": 3_000_000}),
    ("tìm xe", {}),
])
def test_parse(message, expected):
    assert parse_car_query(message) == expected


@pytest.mark.parametrize("message,intent", [
    ("Tìm xe 7 chỗ giá bao nhiêu", "search_car"),
    ("Tôi muốn thuê xe SUV dưới 2 triệu", "search_car"),
    ("Xe SUV vượt km phí bao nhiêu", "policy_inquiry"),
    ("Thuê xe 7 chỗ cần giấy tờ gì", "policy_inquiry"),
    ("Xe bị hỏng giữa đường thì làm thế nào", "emergency"),
    ("Tôi vừa gặp tai nạn", "emergency"),
    ("Bảo hiểm có chi trả khi tai nạn không", "policy_inquiry"),
])
def test_intent(message, intent):
    assert detect_intent(message) == intent


def test_chat_returns_filtered_cars(monkeypatch):
    seen = {}

    async def fake_search(filters):
        seen.update(filters)
        return [{"id": 6, "brand": "Toyota", "model": "Fortuner", "pricePerDay": 1_700_000, "imageUrls": []}]

    monkeypatch.setattr(chat_api, "search_cars", fake_search)
    monkeypatch.setattr(chat_api, "generate_reply", lambda *a, **k: {"reply": "x", "intent": "error"})
    body = client.post("/ai/chat", json={"message": "Tìm xe 7 chỗ"}).json()
    assert seen == {"seats": [7]}
    assert body["cars"] == [{"id": 6, "name": "Toyota Fortuner", "price_per_day": 1_700_000,
                             "thumbnail": None, "link": "/cars/6"}]
    assert "1 xe" in body["reply"]


def test_emergency_does_not_use_llm(monkeypatch):
    async def hotline():
        return "0236 123 456"

    def boom(*a, **k):
        raise AssertionError("không được gọi LLM")

    monkeypatch.setattr(chat_api, "get_support_hotline", hotline)
    monkeypatch.setattr(chat_api, "generate_reply", boom)
    body = client.post("/ai/chat", json={"message": "Tôi vừa gặp tai nạn"}).json()
    assert body["intent"] == "emergency"
    assert "115" in body["reply"] and "0236 123 456" in body["reply"]


def test_placeholder_hotline_is_not_shown():
    assert "1900-xxxx" not in build_emergency_reply("xe chết máy", "1900-xxxx", "CUSTOMER")


def test_session_keeps_history(monkeypatch):
    monkeypatch.setattr(chat_api, "generate_reply", lambda *a, **k: {"reply": "chào", "intent": "general"})
    monkeypatch.setattr(chat_api, "retrieve_by_source", lambda *a, **k: "")
    first = client.post("/ai/chat", json={"message": "Xin chào"}).json()
    client.post("/ai/chat", json={"message": "Cảm ơn", "session_id": first["session_id"]})
    history = client.get(f"/ai/chat/{first['session_id']}/history").json()["messages"]
    assert [m["content"] for m in history] == ["Xin chào", "chào", "Cảm ơn", "chào"]
