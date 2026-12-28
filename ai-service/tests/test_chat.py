import asyncio

import httpx
import pytest
from fastapi.testclient import TestClient

import app.api.chat as chat_api
import app.services.backend_client as backend_client
from app.services.llm_service import ROLE_SYSTEM_PROMPTS, build_policy_rules, build_system_prompt
from main import app

client = TestClient(app)


def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "healthy"


def test_chat():
    response = client.post("/ai/chat", json={
        "message": "Xin chào"
    })
    assert response.status_code == 200
    assert "reply" in response.json()


@pytest.fixture
def config_api(monkeypatch):
    """Giả lập GET /public/config, đếm số lần gọi; đặt data = None để giả lập mất kết nối."""
    state = {"calls": 0, "data": {"refund_4_to_24h_percent": "65"}}

    class FakeClient:
        def __init__(self, **kwargs):
            pass

        async def __aenter__(self):
            return self

        async def __aexit__(self, *args):
            return False

        async def get(self, url):
            assert url.endswith("/public/config")
            state["calls"] += 1
            if state["data"] is None:
                raise httpx.ConnectError("mất kết nối")
            return httpx.Response(200, json={"data": state["data"]})

    monkeypatch.setattr(backend_client.httpx, "AsyncClient", FakeClient)
    monkeypatch.setattr(backend_client, "_config_cache", {"data": {}, "expires": 0.0})
    return state


def test_policy_uses_admin_config():
    rules = build_policy_rules({
        "refund_before_24h_percent": "90.00", "refund_4_to_24h_percent": "62.5",
        "refund_before_4h_percent": "0", "refund_after_pickup_percent": "10",
        "default_deposit_percent": "40", "driver_fee_per_day": "650000",
        "support_hotline": "0236 123 456",
    })
    assert "từ 24h trở lên: hoàn 90%" in rules
    assert "từ 4h đến dưới 24h: hoàn 62.5%" in rules
    assert "dưới 4h: không hoàn cọc" in rules
    assert "sau giờ nhận xe: hoàn 10%" in rules
    assert "40% tổng tiền thuê" in rules and "650,000đ/ngày" in rules
    assert "0236 123 456" in rules


@pytest.mark.parametrize("config", [None, {}, {"refund_4_to_24h_percent": "abc", "refund_before_4h_percent": None}])
def test_policy_falls_back_to_defaults(config):
    rules = build_policy_rules(config)
    assert "từ 24h trở lên: hoàn 100%" in rules
    assert "từ 4h đến dưới 24h: hoàn 70%" in rules
    assert "dưới 4h: hoàn 50%" in rules
    assert "sau giờ nhận xe: không hoàn cọc" in rules
    assert "1900-xxxx" not in rules


@pytest.mark.parametrize("role", ROLE_SYSTEM_PROMPTS)
def test_every_role_prompt_has_current_policy(role):
    prompt = build_system_prompt(role, {"refund_4_to_24h_percent": "65"})
    assert "hoàn 65%" in prompt and "hoàn 70%" not in prompt
    assert "chủ xe chưa duyệt khi đến giờ nhận xe: hoàn 100%" in prompt


def test_public_config_is_cached(config_api):
    first = asyncio.run(backend_client.get_public_config())
    assert asyncio.run(backend_client.get_public_config()) == first == {"refund_4_to_24h_percent": "65"}
    assert config_api["calls"] == 1


def test_public_config_when_backend_down(config_api):
    config_api["data"] = None
    assert asyncio.run(backend_client.get_public_config()) == {}
    assert asyncio.run(backend_client.get_support_hotline()) is None
    assert config_api["calls"] == 1  # không gọi lại liên tục khi backend lỗi


def test_public_config_keeps_last_value_when_backend_down(config_api):
    first = asyncio.run(backend_client.get_public_config())
    config_api["data"] = None
    backend_client._config_cache["expires"] = 0.0
    assert asyncio.run(backend_client.get_public_config()) == first
    assert config_api["calls"] == 2


def test_chat_passes_config_to_llm(monkeypatch, config_api):
    seen = {}

    def fake_reply(*args, **kwargs):
        seen.update(kwargs)
        return {"reply": "x", "intent": "general"}

    monkeypatch.setattr(chat_api, "generate_reply", fake_reply)
    monkeypatch.setattr(chat_api, "retrieve_by_source", lambda *a, **k: "")
    assert client.post("/ai/chat", json={"message": "Chính sách hủy cọc"}).status_code == 200
    assert seen["config"] == {"refund_4_to_24h_percent": "65"}
