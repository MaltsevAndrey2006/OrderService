package andrey.dev.orderservice.repository;

import andrey.dev.orderservice.entity.Order;
import andrey.dev.orderservice.enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    List<Order> findByUserIdAndDeletedFalse(Long userId);

    Page<Order> findByUserIdAndDeletedFalse(Long userId, Pageable pageable);

    Optional<Order> findByIdAndDeletedFalse(Long id);

    boolean existsByIdAndDeletedFalse(Long id);

    long countByUserIdAndDeletedFalse(Long userId);

    @Modifying
    @Transactional
    @Query("UPDATE Order o SET o.status = :status WHERE o.id = :id AND o.deleted = false")
    int updateStatus(@Param("id") Long id, @Param("status") Status status);

    @Modifying
    @Transactional
    @Query("UPDATE Order o SET o.deleted = true WHERE o.id = :id")
    int softDelete(@Param("id") Long id);

    Page<Order> findAllByDeletedFalse(Pageable pageable);

    List<Order> findByUserIdAndStatusAndDeletedFalse(Long userId, Status status);

    Page<Order> findByCreatedAtBetweenAndDeletedFalse(LocalDateTime start, LocalDateTime end, Pageable pageable);

}
