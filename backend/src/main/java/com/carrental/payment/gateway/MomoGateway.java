package com.carrental.payment.gateway;

import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.payment.entity.Payment;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
@Slf4j
public class MomoGateway implements PaymentGateway {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Mã MoMo báo giao dịch còn đang xử lý, chưa thành công cũng chưa thất bại. */
    private static final Set<String> PENDING_CODES = Set.of("1000", "7000", "7002", "9000");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${payment.momo.partner-code:DEMO}")
    String partnerCode;

    @Value("${payment.momo.access-key:DEMO_ACCESS}")
    String accessKey;

    @Value("${payment.momo.secret-key:DEMO_SECRET}")
    String secretKey;

    @Value("${payment.momo.endpoint:https://test-payment.momo.vn/v2/gateway/api/create}")
    String endpoint;

    @Value("${payment.momo.return-url:http://localhost:8080/api/v1/payments/callback/momo}")
    String returnUrl;

    @Value("${payment.momo.notify-url:http://localhost:8080/api/v1/payments/callback/momo}")
    String notifyUrl;

    /** true khi đã cấu hình khóa MoMo (sandbox hoặc production); false khi còn dùng khóa DEMO. */
    public boolean isLive() {
        return isSet(partnerCode, "DEMO") && isSet(accessKey, "DEMO_ACCESS") && isSet(secretKey, "DEMO_SECRET");
    }

    private static boolean isSet(String value, String demoValue) {
        return value != null && !value.isBlank() && !demoValue.equals(value);
    }

    /**
     * Gọi API tạo giao dịch của MoMo và trả về payUrl.
     * Chưa cấu hình khóa thì trả về null: thanh toán đi qua mock-success.
     */
    @Override
    public String createPaymentUrl(Payment payment) {
        if (!isLive()) {
            log.info("Momo: DEMO credentials, payment {} will be simulated", payment.getId());
            return null;
        }
        String requestId = UUID.randomUUID().toString();
        String orderId = payment.getTransactionId();
        String orderInfo = "Thanh toan don hang " + orderId;

        String signature = hmacSHA256("accessKey=" + accessKey
                + "&amount=" + payment.getAmount()
                + "&extraData="
                + "&ipnUrl=" + notifyUrl
                + "&orderId=" + orderId
                + "&orderInfo=" + orderInfo
                + "&partnerCode=" + partnerCode
                + "&redirectUrl=" + returnUrl
                + "&requestId=" + requestId
                + "&requestType=captureWallet", secretKey);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", partnerCode);
        body.put("requestId", requestId);
        body.put("amount", payment.getAmount());
        body.put("orderId", orderId);
        body.put("orderInfo", orderInfo);
        body.put("redirectUrl", returnUrl);
        body.put("ipnUrl", notifyUrl);
        body.put("requestType", "captureWallet");
        body.put("extraData", "");
        body.put("lang", "vi");
        body.put("signature", signature);

        try {
            HttpResponse<String> res = http.send(HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonNode json = JSON.readTree(res.body());
            String payUrl = json.path("payUrl").asText("");
            if (json.path("resultCode").asInt(-1) != 0 || payUrl.isBlank()) {
                log.warn("Momo: create failed for {}: HTTP {}, resultCode={}, message={}", orderId,
                        res.statusCode(), json.path("resultCode").asText(), json.path("message").asText());
                throw new BadRequestException(ErrorCode.PAYMENT_FAILED,
                        "MoMo từ chối tạo giao dịch: " + json.path("message").asText("không rõ lý do"));
            }
            log.info("Momo: created payment {} for order {}", payment.getId(), orderId);
            return payUrl;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED, "Không kết nối được MoMo, vui lòng thử lại");
        } catch (java.io.IOException e) {
            log.warn("Momo: cannot reach gateway: {}", e.getMessage());
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED, "Không kết nối được MoMo, vui lòng thử lại");
        }
    }

    public boolean isPaymentPending(String callbackData) {
        return PENDING_CODES.contains(nvl(extractField(callbackData, "resultCode")));
    }

    /** Số tiền MoMo báo đã thu; null nếu payload không có. */
    public Long extractAmount(String callbackData) {
        String amount = extractField(callbackData, "amount");
        return amount != null && amount.matches("[0-9]{1,15}") ? Long.valueOf(amount) : null;
    }

    @Override
    public boolean verifySignature(String params) {
        log.info("Momo: Verifying signature");
        if (params == null || params.isBlank()) {
            return false;
        }
        // Chế độ demo (chưa cấu hình secret thật): KHÔNG nhận callback từ bên ngoài,
        // vì không có cách nào kiểm chứng. Demo đi qua POST /payments/{id}/mock-success (cần JWT).
        if (secretKey == null || secretKey.isBlank() || "DEMO_SECRET".equals(secretKey)) {
            log.warn("Momo: callback rejected — gateway is running with DEMO credentials");
            return false;
        }
        String received = extractField(params, "signature");
        if (received == null) {
            return false;
        }
        // Chuỗi ký IPN theo tài liệu MoMo v2 (các trường sắp xếp theo alphabet)
        String raw = "accessKey=" + accessKey
                + "&amount=" + nvl(extractField(params, "amount"))
                + "&extraData=" + nvl(extractField(params, "extraData"))
                + "&message=" + nvl(extractField(params, "message"))
                + "&orderId=" + nvl(extractField(params, "orderId"))
                + "&orderInfo=" + nvl(extractField(params, "orderInfo"))
                + "&orderType=" + nvl(extractField(params, "orderType"))
                + "&partnerCode=" + nvl(extractField(params, "partnerCode"))
                + "&payType=" + nvl(extractField(params, "payType"))
                + "&requestId=" + nvl(extractField(params, "requestId"))
                + "&responseTime=" + nvl(extractField(params, "responseTime"))
                + "&resultCode=" + nvl(extractField(params, "resultCode"))
                + "&transId=" + nvl(extractField(params, "transId"));
        String expected = hmacSHA256(raw, secretKey);
        return java.security.MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                received.getBytes(StandardCharsets.UTF_8));
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    /** Lấy giá trị 1 trường từ payload JSON ({"k": "v"} hoặc {"k": 123}) hoặc form-urlencoded (k=v&...). */
    private static String extractField(String payload, String key) {
        String k = java.util.regex.Pattern.quote(key);
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + k + "\"\\s*:\\s*(?:\"((?:[^\"\\\\]|\\\\.)*)\"|(-?[0-9]+))")
                .matcher(payload);
        if (m.find()) {
            return m.group(1) != null ? unescape(m.group(1)) : m.group(2);
        }
        m = java.util.regex.Pattern.compile("(?:^|[?&])" + k + "=([^&]*)").matcher(payload);
        if (m.find()) {
            return java.net.URLDecoder.decode(m.group(1), StandardCharsets.UTF_8);
        }
        return null;
    }

    /** MoMo ký trên giá trị gốc, còn JSON có thể chứa \\uXXXX hoặc \\/ nên phải giải mã trước khi so chữ ký. */
    private static String unescape(String s) {
        if (s.indexOf('\\') < 0) return s;
        try {
            return JSON.readValue("\"" + s + "\"", String.class);
        } catch (java.io.IOException e) {
            return s;
        }
    }

    @Override
    public String extractGatewayTransactionId(String callbackData) {
        log.info("Momo: Extracting transaction id");
        if (callbackData != null) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"transId\"\\s*:\\s*([0-9]+)").matcher(callbackData);
            if (m.find()) return m.group(1);
            java.util.regex.Matcher m2 = java.util.regex.Pattern.compile("(?:^|[?&])transId=([^&]+)").matcher(callbackData);
            if (m2.find()) return m2.group(1);
        }
        return "MOMO_" + System.currentTimeMillis();
    }

    @Override
    public boolean isPaymentSuccess(String callbackData) {
        log.info("Momo: Checking payment success");
        return callbackData != null && "0".equals(extractField(callbackData, "resultCode"));
    }

    private String hmacSHA256(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            log.error("Error creating HMAC SHA256: {}", e.getMessage());
            return "";
        }
    }
}