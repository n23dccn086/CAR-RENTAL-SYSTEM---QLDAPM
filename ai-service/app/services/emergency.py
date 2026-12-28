"""Hướng dẫn khẩn cấp cố định (UC-AI04). Không qua LLM: việc an toàn không được phép sai hoặc chờ."""

DEFAULT_HOTLINE = "1900-xxxx"


def build_emergency_reply(message: str, hotline: str | None, role: str) -> str:
    msg = message.lower()
    has_hotline = bool(hotline) and hotline != DEFAULT_HOTLINE
    accident = any(w in msg for w in ["tai nạn", "va chạm", "đâm", "tông", "bị thương", "cháy"])

    if accident:
        steps = [
            "Dừng xe, bật đèn cảnh báo, đưa mọi người ra chỗ an toàn.",
            "Có người bị thương gọi 115. Có cháy nổ gọi 114. Báo công an giao thông 113.",
            "Giữ nguyên hiện trường, chụp ảnh xe, biển số và khu vực xung quanh.",
        ]
    else:
        steps = [
            "Tấp xe vào lề an toàn, bật đèn cảnh báo, đặt vật cảnh báo phía sau xe.",
            "Không tự sửa và không tiếp tục chạy nếu xe báo lỗi hoặc có mùi khét, khói.",
            "Chụp ảnh tình trạng xe và đèn báo trên đồng hồ.",
        ]
    if role == "CUSTOMER":
        steps.append("Bấm \"Báo sự cố cho chuyến đi\" bên dưới, chọn đơn đang thuê và gửi báo sự cố để chủ xe, quản trị viên nhận tin.")
    elif role == "GUEST":
        steps.append("Đăng nhập, mở đơn đang thuê và bấm \"Báo sự cố\" để chủ xe nhận tin.")
    steps.append(
        f"Gọi tổng đài hỗ trợ: {hotline}." if has_hotline
        else "Gọi chủ xe theo số điện thoại ghi trong chi tiết đơn."
    )
    return "Bạn hãy làm lần lượt:\n" + "\n".join(f"{i}. {s}" for i, s in enumerate(steps, 1))
