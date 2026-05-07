package edu.iuh.fit.paymentservice.service;

import edu.iuh.fit.paymentservice.controller.NotificationController;
import edu.iuh.fit.paymentservice.entity.Payment;
import edu.iuh.fit.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final NotificationController notificationController;

    @Value("${order.service.url}")
    private String orderServiceUrl;

    public Payment processPayment(Payment payment) {
        String checkOrderUrl = orderServiceUrl + "/" + payment.getOrderId();
        System.out.println(">>> [PAYMENT-SERVICE] Đang gọi Order Service tại: " + checkOrderUrl);

        try {
            ResponseEntity<Object> response = restTemplate.getForEntity(checkOrderUrl, Object.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Đơn hàng không tồn tại!");
            }
        } catch (Exception e) {
            System.err.println(">>> [PAYMENT-SERVICE] Lỗi xác thực đơn hàng: " + e.getMessage());
            throw new RuntimeException("Lỗi xác thực đơn hàng: " + e.getMessage());
        }

        payment.setStatus("SUCCESS");
        Payment savedPayment = paymentRepository.save(payment);

        try {
            String updateStatusUrl = orderServiceUrl + "/" + payment.getOrderId() + "/status?status=PAID";
            System.out.println(">>> [PAYMENT-SERVICE] Đang cập nhật trạng thái đơn hàng tại: " + updateStatusUrl);
            restTemplate.put(updateStatusUrl, null);
        } catch (Exception e) {
            System.err.println(">>> [PAYMENT-SERVICE] Lỗi cập nhật trạng thái: " + e.getMessage());
        }

        String msg = "User A đã đặt đơn #" + payment.getOrderId() + " thành công";
        notificationController.broadcast(msg);
        System.out.println("************************************************************");
        System.out.println(msg);
        System.out.println("************************************************************");

        return savedPayment;
    }
}
