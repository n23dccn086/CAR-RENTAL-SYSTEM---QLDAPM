package com.carrental.payment.gateway;

import com.carrental.common.exception.BadRequestException;
import com.carrental.payment.entity.Payment;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

/** Gọi API tạo giao dịch MoMo qua HTTP thật tới một máy chủ giả tại chỗ. */
class MomoGatewayCreateTest {

    private HttpServer server;
    private MomoGateway gateway;
    private volatile String received;
    private volatile String reply;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/create", ex -> {
            received = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] out = reply.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        gateway = new MomoGateway();
        set("partnerCode", "MOMOTEST");
        set("accessKey", "ACCESS_TEST");
        set("secretKey", "SECRET_TEST");
        set("endpoint", "http://127.0.0.1:" + server.getAddress().getPort() + "/create");
        set("returnUrl", "http://localhost/return");
        set("notifyUrl", "http://localhost/ipn");
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void set(String field, String value) {
        ReflectionTestUtils.setField(gateway, field, value);
    }

    private static Payment payment() {
        return Payment.builder().id(1L).amount(600_000L).transactionId("TXN_1").build();
    }

    private static String hmac(String raw) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("SECRET_TEST".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(raw.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("Gửi đúng nội dung, đúng chữ ký, trả về payUrl của MoMo")
    void returnsPayUrl() throws Exception {
        reply = "{\"resultCode\":0,\"message\":\"OK\",\"payUrl\":\"https://test-payment.momo.vn/pay/abc\"}";
        assertEquals("https://test-payment.momo.vn/pay/abc", gateway.createPaymentUrl(payment()));

        JsonNode body = new ObjectMapper().readTree(received);
        assertEquals(600_000L, body.path("amount").asLong());
        assertEquals("TXN_1", body.path("orderId").asText());
        assertEquals("captureWallet", body.path("requestType").asText());
        assertFalse(body.has("accessKey"));
        assertEquals(hmac("accessKey=ACCESS_TEST&amount=600000&extraData=&ipnUrl=http://localhost/ipn&orderId=TXN_1"
                + "&orderInfo=Thanh toan don hang TXN_1&partnerCode=MOMOTEST&redirectUrl=http://localhost/return"
                + "&requestId=" + body.path("requestId").asText() + "&requestType=captureWallet"),
                body.path("signature").asText());
    }

    @Test
    @DisplayName("MoMo từ chối: báo lỗi, không trả URL")
    void rejectedByMomo() {
        reply = "{\"resultCode\":22,\"message\":\"Số tiền vượt hạn mức\"}";
        var e = assertThrows(BadRequestException.class, () -> gateway.createPaymentUrl(payment()));
        assertTrue(e.getMessage().contains("Số tiền vượt hạn mức"));
    }

    @Test
    @DisplayName("Không nối được MoMo: báo lỗi rõ ràng")
    void unreachable() {
        server.stop(0);
        assertThrows(BadRequestException.class, () -> gateway.createPaymentUrl(payment()));
    }

    @Test
    @DisplayName("Khóa DEMO: không gọi mạng, trả null để đi đường giả lập")
    void demoDoesNotCallNetwork() {
        set("secretKey", "DEMO_SECRET");
        assertNull(gateway.createPaymentUrl(payment()));
        assertNull(received);
    }

    @Test
    @DisplayName("Redirect dạng query string có tiếng Việt và IPN có \\uXXXX đều kiểm được chữ ký")
    void verifiesRedirectAndEscapedJson() throws Exception {
        String sig = hmac("accessKey=ACCESS_TEST&amount=600000&extraData=&message=Thành công.&orderId=TXN_1"
                + "&orderInfo=Thanh toan&orderType=momo_wallet&partnerCode=MOMOTEST&payType=qr&requestId=r1"
                + "&responseTime=1&resultCode=0&transId=2");
        String query = "partnerCode=MOMOTEST&orderId=TXN_1&requestId=r1&amount=600000&orderInfo=Thanh+toan"
                + "&orderType=momo_wallet&transId=2&resultCode=0&message=Th%C3%A0nh%20c%C3%B4ng.&payType=qr"
                + "&responseTime=1&extraData=&signature=" + sig;
        String json = "{\"partnerCode\":\"MOMOTEST\",\"orderId\":\"TXN_1\",\"requestId\":\"r1\",\"amount\":600000,"
                + "\"orderInfo\":\"Thanh toan\",\"orderType\":\"momo_wallet\",\"transId\":2,\"resultCode\":0,"
                + "\"message\":\"Th\\u00e0nh c\\u00f4ng.\",\"payType\":\"qr\",\"responseTime\":1,\"extraData\":\"\","
                + "\"signature\":\"" + sig + "\"}";
        assertTrue(gateway.verifySignature(query));
        assertTrue(gateway.verifySignature(json));
        assertTrue(gateway.isPaymentSuccess(query));
        assertEquals(600_000L, gateway.extractAmount(json));
        assertFalse(gateway.isPaymentSuccess("message=resultCode=0&resultCode=1006"));
        assertTrue(gateway.isPaymentPending("resultCode=7000"));
    }
}
