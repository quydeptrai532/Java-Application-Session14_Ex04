package com.example.ex04.service;

import com.example.ex04.entity.Order;
import com.example.ex04.entity.Product;
import com.example.ex04.repository.OrderRepository;
import com.example.ex04.repository.ProductRepository; // Giả định bạn đã tạo file này như ex02/03
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class InventoryService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    // 1. NGHIỆP VỤ CHECKOUT TẠO ĐƠN
    @Transactional(rollbackFor = Exception.class)
    public String checkout(Long productId, int quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại!"));

        if (product.getStock() < quantity) {
            return "Hết hàng!";
        }

        // Trừ tồn kho ngay lập tức
        product.setStock(product.getStock() - quantity);
        productRepository.save(product);

        // Tạo đơn hàng trạng thái PENDING, giữ chỗ 15 phút
        Order order = new Order();
        order.setProductId(productId);
        order.setQuantity(quantity);
        order.setStatus("PENDING");
        order.setExpireAt(LocalDateTime.now().plusMinutes(15)); // Hết hạn sau 15p

        orderRepository.save(order);

        return "Tạo đơn thành công, vui lòng thanh toán trong 15 phút!";
    }

    // 2. LẬP LỊCH CHẠY NGẦM HOÀN KHO (Chạy mỗi 60 giây)
    @Scheduled(fixedRate = 60000)
    public void releaseExpiredInventory() {
        System.out.println("Đang quét các đơn hàng quá hạn thanh toán...");

        // Lấy danh sách các đơn đã quá 15 phút
        List<Order> expiredOrders = orderRepository.findExpiredOrders(LocalDateTime.now());

        for (Order order : expiredOrders) {
            try {
                // Tách giao dịch riêng cho từng đơn để tránh 1 đơn lỗi làm chết toàn bộ mẻ quét
                restoreStockForOrder(order);
            } catch (Exception e) {
                // Log lỗi và tiếp tục chạy đơn tiếp theo (Tránh bẫy sập dây chuyền)
                System.err.println("Lỗi hoàn kho cho đơn hàng ID " + order.getId() + ": " + e.getMessage());
            }
        }
    }

    // 3. NGHIỆP VỤ HOÀN KHO CHO 1 ĐƠN CỤ THỂ
    @Transactional(rollbackFor = Exception.class)
    public void restoreStockForOrder(Order order) {
        Product product = productRepository.findById(order.getProductId()).orElse(null);

        // Trả lời cho bẫy dữ liệu: Nếu sản phẩm bị xóa vật lý, bỏ qua cộng kho, chỉ hủy đơn
        if (product != null) {
            product.setStock(product.getStock() + order.getQuantity());
            productRepository.save(product);
        }

        // Cập nhật trạng thái đơn hàng
        order.setStatus("CANCELLED");
        orderRepository.save(order);

        System.out.println("Đã hủy đơn " + order.getId() + " và hoàn lại " + order.getQuantity() + " sản phẩm.");
    }
}