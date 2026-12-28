package com.carrental.common.controller;

import com.carrental.admin.service.ConfigHelper;
import com.carrental.common.dto.ApiResponse;
import com.carrental.payment.gateway.MomoGateway;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Public config API — không cần auth.
 * Chỉ expose các config an toàn cho public.
 */
@RestController
@RequestMapping("/public/config")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class PublicConfigController {

    ConfigHelper configHelper;
    MomoGateway momoGateway;

    /**
     * Lấy TẤT CẢ config public trong 1 request.
     * GET /api/v1/public/config
     */
    @GetMapping
    public ApiResponse<Map<String, String>> getPublicConfigs() {
        Map<String, String> result = new HashMap<>();
        result.put("support_hotline", configHelper.getSupportHotline());
        result.put("support_email", configHelper.getSupportEmail());
        // ★ MỚI: Thêm % cọc mặc định
        result.put("default_deposit_percent",
                configHelper.getDefaultDepositPercent().toPlainString());
        result.put("driver_fee_per_day", String.valueOf(configHelper.getDriverFeePerDay()));
        // Mức hoàn cọc khi khách hủy, chatbot dùng để trả lời đúng cấu hình
        result.put("refund_before_24h_percent", configHelper.getRefundBefore24hPercent().toPlainString());
        result.put("refund_4_to_24h_percent", configHelper.getRefund4To24hPercent().toPlainString());
        result.put("refund_before_4h_percent", configHelper.getRefundBefore4hPercent().toPlainString());
        result.put("refund_after_pickup_percent", configHelper.getRefundAfterPickupPercent().toPlainString());
        // Nối cổng thật thì chỉ còn MoMo nhận được tiền; các phương thức khác chỉ để mô phỏng
        result.put("payment_methods", momoGateway.isLive() ? "MOMO" : "MOMO,ZALOPAY,VNPAY,BANKING");
        return ApiResponse.success(result);
    }

    /**
     * Lấy 1 config theo key.
     * GET /api/v1/public/config/{key}
     * Whitelist: support_hotline, support_email, default_deposit_percent, driver_fee_per_day,
     * refund_before_24h_percent, refund_4_to_24h_percent, refund_before_4h_percent, refund_after_pickup_percent
     */
    @GetMapping("/{key}")
    public ApiResponse<String> getConfig(@PathVariable String key) {
        String value = switch (key) {
            case "support_hotline" -> configHelper.getSupportHotline();
            case "support_email" -> configHelper.getSupportEmail();
            case "default_deposit_percent" ->
                    configHelper.getDefaultDepositPercent().toPlainString();
            case "driver_fee_per_day" -> String.valueOf(configHelper.getDriverFeePerDay());
            case "refund_before_24h_percent" -> configHelper.getRefundBefore24hPercent().toPlainString();
            case "refund_4_to_24h_percent" -> configHelper.getRefund4To24hPercent().toPlainString();
            case "refund_before_4h_percent" -> configHelper.getRefundBefore4hPercent().toPlainString();
            case "refund_after_pickup_percent" -> configHelper.getRefundAfterPickupPercent().toPlainString();
            default -> null;
        };

        if (value == null) {
            return ApiResponse.error(4004, "Config không tồn tại hoặc không public");
        }
        return ApiResponse.success(value);
    }
}