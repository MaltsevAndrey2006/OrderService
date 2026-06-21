package andrey.dev.orderservice.repository;

import andrey.dev.orderservice.entity.Item;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    Optional<Item> findByName(String name);

    List<Item> findByPriceGreaterThan(BigDecimal price);

    List<Item> findByPriceBetween(BigDecimal min, BigDecimal max);

    List<Item> findByNameContainingIgnoreCase(String name);

    List<Item> findByPriceLessThan(BigDecimal price);

    @Query("SELECT i FROM Item i")
    List<Item> findAllWithPagination(Pageable pageable);
}
