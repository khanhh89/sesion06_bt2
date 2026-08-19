package com.rikkei.rikkeipay;

import com.rikkei.rikkeipay.dto.TransferRequest;
import com.rikkei.rikkeipay.dto.TransferResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Description;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.function.Function;

@SpringBootApplication
public class RikkeiPayBt2Application {

    private static final Logger log = LoggerFactory.getLogger(RikkeiPayBt2Application.class);

    public static void main(String[] args) {
        SpringApplication.run(RikkeiPayBt2Application.class, args);
    }

    @Bean
    @SuppressWarnings("unchecked")
    public CommandLineRunner runToolRegistrationDemo(
            ApplicationContext context,
            Function<TransferRequest, TransferResponse> bankTransferTool
    ) {
        return args -> {
            log.info("==========================================================================");
            log.info("   RIKKEIPAY ASSISTANT - BÀI 2: ĐĂNG KÝ & CHẠY THỬ SPRING AI FUNCTION TOOL ");
            log.info("==========================================================================");

            // 1. Kiểm tra sự tồn tại của Bean trong Spring Context
            boolean containsBean = context.containsBean("bankTransferTool");
            log.info("🔍 Kiểm tra Spring Application Context có chứa Bean 'bankTransferTool': {}", containsBean);

            if (containsBean) {
                Object bean = context.getBean("bankTransferTool");
                log.info("✅ Bean Name: 'bankTransferTool'");
                log.info("✅ Bean Type: {}", bean.getClass().getName());

                // Đọc Metadata Description được đăng ký trên Config Method
                try {
                    Object configBean = context.getBean("bankToolConfig");
                    Method method = configBean.getClass().getMethod("bankTransferTool", com.rikkei.rikkeipay.service.CoreBankingService.class);
                    Description descriptionAnno = method.getAnnotation(Description.class);
                    if (descriptionAnno != null) {
                        log.info("📋 METADATA DESCRIPTION TRUYỀN CHO LLM:\n\"{}\"", descriptionAnno.value());
                    }
                } catch (Exception e) {
                    log.warn("Không thể trích xuất metadata description qua reflection: {}", e.getMessage());
                }
            }

            log.info("\n--------------------------------------------------------------------------");
            log.info("          THỰC THI THỬ NGHIỆM GỌI SPRING AI TOOL (FUNCTION BEAN)          ");
            log.info("--------------------------------------------------------------------------\n");

            // KỊCH BẢN 1: Chuyển khoản thành công (Số dư tài khoản ACC-1001 = 10,000,000 VND)
            log.info("▶ [KỊCH BẢN 1] Thực thi Tool với tài khoản ĐỦ SỐ DƯ (ACC-1001 có 10tr, chuyển 2.5tr)...");
            TransferRequest requestSuccess = new TransferRequest(
                    "ACC-1001",
                    "098765432109",
                    "VCB",
                    new BigDecimal("2500000.00"),
                    "Thanh toán hóa đơn thiết bị Rikkei"
            );
            TransferResponse responseSuccess = bankTransferTool.apply(requestSuccess);
            log.info("📌 Kết quả Kịch bản 1: Status = {}, TransactionId = {}, Message = {}\n",
                    responseSuccess.status(), responseSuccess.transactionId(), responseSuccess.message());

            // KỊCH BẢN 2: Chuyển khoản thất bại do THIẾU SỐ DƯ (ACC-1002 có 50,000 VND, chuyển 500,000 VND)
            log.info("▶ [KỊCH BẢN 2] Thực thi Tool với tài khoản THIẾU SỐ DƯ (ACC-1002 có 50k, chuyển 500k)...");
            TransferRequest requestFailBalance = new TransferRequest(
                    "ACC-1002",
                    "190123456789",
                    "MB",
                    new BigDecimal("500000.00"),
                    "Chuyển tiền mua quà sinh nhật"
            );
            TransferResponse responseFailBalance = bankTransferTool.apply(requestFailBalance);
            log.info("📌 Kết quả Kịch bản 2: Status = {}, TransactionId = {}, Message = {}\n",
                    responseFailBalance.status(), responseFailBalance.transactionId(), responseFailBalance.message());

            // KỊCH BẢN 3: Chuyển khoản thất bại do LỖI VALIDATION (Mã ngân hàng 'INVALID_BANK')
            log.info("▶ [KỊCH BẢN 3] Thực thi Tool với dữ liệu LỖI VALIDATION (BankCode = INVALID_BANK)...");
            TransferRequest requestFailValidation = new TransferRequest(
                    "ACC-1001",
                    "012345",
                    "INVALID_BANK",
                    new BigDecimal("50000.00"),
                    "Chuyển tiền qua ngân hàng không hỗ trợ"
            );
            TransferResponse responseFailValidation = bankTransferTool.apply(requestFailValidation);
            log.info("📌 Kết quả Kịch bản 3: Status = {}, Message = {}\n",
                    responseFailValidation.status(), responseFailValidation.message());

            log.info("==========================================================================");
            log.info("    HOÀN THÀNH KIỂM THỬ ĐĂNG KÝ VÀ VẬN HÀNH SPRING AI BANK TRANSFER TOOL   ");
            log.info("==========================================================================");
        };
    }
}
