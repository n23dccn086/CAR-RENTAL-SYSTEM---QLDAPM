import time

import httpx
from app.core.config import get_settings

settings = get_settings()

CONFIG_TTL = 60.0  # giây giữ cấu hình trong bộ nhớ
CONFIG_RETRY = 10.0  # giây chờ trước khi gọi lại khi backend lỗi
_config_cache: dict = {"data": {}, "expires": 0.0}


async def get_my_bookings(token: str) -> list:
    """Gọi Spring Boot để lấy danh sách đơn của user (cần JWT)."""
    try:
        async with httpx.AsyncClient(timeout=5.0) as client:
            response = await client.get(
                f"{settings.backend_url}/bookings/my",
                headers={"Authorization": f"Bearer {token}"}
            )
            if response.status_code == 200:
                data = response.json()
                return data.get("data", [])
            return {"error": f"HTTP {response.status_code}"}
    except Exception as e:
        return {"error": str(e)}


async def search_cars(filters: dict | None = None, limit: int = 10) -> list | dict:
    """Gọi Spring Boot để tìm xe còn khả dụng theo bộ lọc của car_query.parse_car_query."""
    try:
        params = {**(filters or {}), "limit": limit}

        async with httpx.AsyncClient(timeout=5.0) as client:
            response = await client.get(
                f"{settings.backend_url}/cars",
                params=params
            )
            if response.status_code == 200:
                return response.json().get("data", {}).get("cars", [])
            return {"error": f"HTTP {response.status_code}"}
    except Exception as e:
        return {"error": str(e)}


async def get_public_config() -> dict:
    """Cấu hình công khai do Admin đặt. Backend lỗi thì dùng bản cũ, chưa có bản nào thì trả về rỗng."""
    if time.monotonic() < _config_cache["expires"]:
        return _config_cache["data"]
    ttl = CONFIG_RETRY
    try:
        async with httpx.AsyncClient(timeout=2.0) as client:
            response = await client.get(f"{settings.backend_url}/public/config")
            data = response.json().get("data") if response.status_code == 200 else None
            if isinstance(data, dict) and data:
                _config_cache["data"] = data
                ttl = CONFIG_TTL
    except Exception as e:
        print(f"[Backend] public config: {e}")
    _config_cache["expires"] = time.monotonic() + ttl
    return _config_cache["data"]


async def get_support_hotline() -> str | None:
    """Số tổng đài do Admin cấu hình."""
    return (await get_public_config()).get("support_hotline")


async def get_booking_status(booking_id: int, token: str) -> dict:
    """Lấy chi tiết 1 đơn."""
    try:
        async with httpx.AsyncClient(timeout=5.0) as client:
            response = await client.get(
                f"{settings.backend_url}/bookings/{booking_id}",
                headers={"Authorization": f"Bearer {token}"}
            )
            if response.status_code == 200:
                data = response.json()
                return data.get("data", {})
            return {"error": f"HTTP {response.status_code}"}
    except Exception as e:
        return {"error": str(e)}


async def get_owner_bookings(token: str) -> list:
    """Lấy danh sách đơn hàng của chủ xe (cần JWT role OWNER)."""
    try:
        async with httpx.AsyncClient(timeout=5.0) as client:
            response = await client.get(
                f"{settings.backend_url}/bookings/owner",
                headers={"Authorization": f"Bearer {token}"}
            )
            if response.status_code == 200:
                data = response.json()
                return data.get("data", [])
            return {"error": f"HTTP {response.status_code}"}
    except Exception as e:
        return {"error": str(e)}


async def get_admin_stats(token: str) -> dict:
    """Lấy số liệu tổng quan Dashboard của Admin (cần JWT role ADMIN)."""
    try:
        async with httpx.AsyncClient(timeout=5.0) as client:
            response = await client.get(
                f"{settings.backend_url}/admin/dashboard/stats",
                headers={"Authorization": f"Bearer {token}"}
            )
            if response.status_code == 200:
                data = response.json()
                return data.get("data", {})
            return {"error": f"HTTP {response.status_code}"}
    except Exception as e:
        return {"error": str(e)}