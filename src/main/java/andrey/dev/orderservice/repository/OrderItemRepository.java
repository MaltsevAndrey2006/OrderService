package andrey.dev.orderservice.repository;

import andrey.dev.orderservice.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderId(Long orderId);

    @Query("SELECT oi FROM OrderItem oi JOIN FETCH oi.item WHERE oi.order.id = :orderId")
    List<OrderItem> findByOrderIdWithItems(@Param("orderId") Long orderId);

    Optional<OrderItem> findByOrderIdAndItemId(Long orderId, Long itemId);

    boolean existsByOrderIdAndItemId(Long orderId, Long itemId);

    @Modifying
    @Transactional
    void deleteByOrderId(Long orderId);

    @Modifying
    @Transactional
    void deleteByOrderIdAndItemId(Long orderId, Long itemId);

    @Modifying
    @Transactional
    @Query("UPDATE OrderItem oi SET oi.quantity = :quantity WHERE oi.order.id = :orderId AND oi.item.id = :itemId")
    int updateQuantity(@Param("orderId") Long orderId, @Param("itemId") Long itemId, @Param("quantity") Long quantity);

    @Query("SELECT SUM(oi.quantity) FROM OrderItem oi WHERE oi.order.id = :orderId")
    Long getTotalQuantityByOrderId(@Param("orderId") Long orderId);

    int countByOrderId(Long orderId);
}
