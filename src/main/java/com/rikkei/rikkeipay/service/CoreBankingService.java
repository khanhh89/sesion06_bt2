package com.rikkei.rikkeipay.service;

import com.rikkei.rikkeipay.dto.TransferRequest;
import com.rikkei.rikkeipay.dto.TransferResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service giả lập hệ thống Core Banking của RikkeiPay.
 * Quản lý số dư tài khoản và thực thi giao dịch trừ tiền.
 */
@Service
public class CoreBankingService {

    private static final Logger log = LoggerFactory.getLogger(CoreBankingService.class);

    // Bảng giả lập số dư tài khoản người dùng
    private final Map<String, BigDecimal> accountBalances = new ConcurrentHashMap<>();
    private final Validator validator;

    public CoreBankingService(Validator validator) {
        this.validator = validator;
        // Khởi tạo số dư mặc định cho các tài khoản mẫu
        accountBalances.put("ACC-1001", new BigDecimal("10000000.00")); // 10 Triệu VND
        accountBalances.put("ACC-1002", new BigDecimal("50000.00"));   // 50 Nghìn VND
        accountBalances.put("DEFAULT",  new BigDecimal("5000000.00"));  // 5 Triệu VND
    }

    public BigDecimal getBalance(String accountId) {
        return accountBalances.getOrDefault(accountId, accountBalances.get("DEFAULT"));
    }

    /**
     * Xử lý giao dịch chuyển khoản cho Spring AI Bank Tool.
     *
     * @param request TransferRequest chứa chi tiết giao dịch
     * @return TransferResponse kết quả giao dịch từ Core Banking
     */
    public TransferResponse processTransfer(TransferRequest request) {
        log.info("🏦 CoreBankingService: Bắt đầu xử lý yêu cầu chuyển khoản cho senderAccountId='{}'",
                request != null ? request.senderAccountId() : "NULL");

        if (request == null) {
            return TransferResponse.failed(UUID.randomUUID().toString(), "Yêu cầu chuyển khoản (TransferRequest) không được để trống (null)");
        }

        // 1. Kiểm tra Validation ràng buộc dữ liệu đầu vào
        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder("Lỗi dữ liệu đầu vào: ");
            for (ConstraintViolation<TransferRequest> v : violations) {
                sb.append("[").append(v.getPropertyPath()).append(": ").append(v.getMessage()).append("]; ");
            }
            log.warn("⚠️ CoreBankingService: Dữ liệu giao dịch vi phạm Validation: {}", sb);
            return TransferResponse.failed(UUID.randomUUID().toString(), sb.toString());
        }

        // 2. Kiểm tra số dư tài khoản nguồn
        String senderId = request.senderAccountId();
        BigDecimal currentBalance = getBalance(senderId);
        BigDecimal transferAmount = request.amount();

        log.info("💰 Số dư hiện tại của tài khoản [{}]: {} VND | Số tiền yêu cầu chuyển: {} VND",
                senderId, currentBalance, transferAmount);

        if (currentBalance.compareTo(transferAmount) < 0) {
            String errorMsg = String.format(
                    "Số dư tài khoản [%s] không đủ để thực hiện giao dịch! Số dư hiện tại: %,.2f VND, Cần: %,.2f VND",
                    senderId, currentBalance, transferAmount
            );
            log.error("❌ CoreBankingService: {}", errorMsg);
            return TransferResponse.failed(UUID.randomUUID().toString(), errorMsg);
        }

        // 3. Trừ tiền và ghi nhận giao dịch thành công
        BigDecimal newBalance = currentBalance.subtract(transferAmount);
        accountBalances.put(senderId, newBalance);
        String txId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        log.info("✅ CoreBankingService: Trừ tiền thành công! Số dư mới của [{}]: %,.2f VND. Mã giao dịch: {}",
                senderId, newBalance, txId);

        String successMsg = String.format(
                "Chuyển khoản thành công %,.2f VND từ tài khoản [%s] tới STK [%s] ngân hàng [%s]. Nội dung: '%s'. Số dư còn lại: %,.2f VND",
                transferAmount, senderId, request.receiverAccountNumber(), request.bankCode(), request.description(), newBalance
        );

        return TransferResponse.success(txId, successMsg);
    }
}
