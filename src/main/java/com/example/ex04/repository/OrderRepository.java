package com.example.ex04.repository;

import com.example.ex04.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Hàm tìm các đơn hàng đang PENDING nhưng thời gian hiện tại đã vượt qua expireAt
    @Query("SELECT o FROM Order o WHERE o.status = 'PENDING' AND o.expireAt <= :now")
    List<Order> findExpiredOrders(LocalDateTime now);
}