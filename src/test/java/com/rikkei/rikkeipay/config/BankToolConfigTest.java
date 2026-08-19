package com.rikkei.rikkeipay.config;

import com.rikkei.rikkeipay.dto.TransferRequest;
import com.rikkei.rikkeipay.dto.TransferResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.math.BigDecimal;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("Kiểm thử Đăng ký và Thực thi Spring AI Bank Tool Function Bean")
class BankToolConfigTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private Function<TransferRequest, TransferResponse> bankTransferTool;

    @Test
    @DisplayName("Should register 'bankTransferTool' Bean in Spring Application Context")
    void testBeanRegistration() {
        assertTrue(context.containsBean("bankTransferTool"), "Spring Context phải chứa Bean tên 'bankTransferTool'");
        assertNotNull(bankTransferTool, "Function Bean bankTransferTool phải được autowire thành công");
    }

    @Test
    @DisplayName("Should execute transfer successfully when balance is sufficient")
    void testExecuteTransferSuccess() {
        TransferRequest request = new TransferRequest(
                "ACC-1001",
                "0123456789",
                "VCB",
                new BigDecimal("1000000.00"),
                "Chuyển khoản thanh toán"
        );

        TransferResponse response = bankTransferTool.apply(request);
        assertNotNull(response);
        assertEquals("SUCCESS", response.status(), "Giao dịch phải thành công khi đủ số dư");
        assertNotNull(response.transactionId(), "Giao dịch thành công phải có mã transactionId");
        assertTrue(response.message().contains("Chuyển khoản thành công"));
    }

    @Test
    @DisplayName("Should fail transfer when account balance is insufficient")
    void testExecuteTransferInsufficientBalance() {
        TransferRequest request = new TransferRequest(
                "ACC-1002", // Balance = 50,000 VND
                "0123456789",
                "TCB",
                new BigDecimal("500000.00"), // Require 500,000 VND
                "Chuyển khoản vượt số dư"
        );

        TransferResponse response = bankTransferTool.apply(request);
        assertNotNull(response);
        assertEquals("FAILED", response.status(), "Giao dịch phải thất bại khi không đủ số dư");
        assertTrue(response.message().contains("không đủ để thực hiện giao dịch"));
    }

    @Test
    @DisplayName("Should fail transfer when input data violates validation constraints")
    void testExecuteTransferInvalidValidation() {
        TransferRequest request = new TransferRequest(
                "ACC-1001",
                "123", // Short account number
                "INVALID_BANK",
                new BigDecimal("5000.00"), // < 10,000 VND
                "Chuyển khoản sai dữ liệu"
        );

        TransferResponse response = bankTransferTool.apply(request);
        assertNotNull(response);
        assertEquals("FAILED", response.status(), "Giao dịch phải thất bại khi vi phạm validation");
        assertTrue(response.message().contains("Lỗi dữ liệu đầu vào"));
    }
}
