package com.pugazhtex.repository;

import com.pugazhtex.model.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrder_Id(Long orderId);
    List<OrderItem> findByOrder_IdIn(Collection<Long> orderIds);
    boolean existsByProductImage(String productImage);
}
