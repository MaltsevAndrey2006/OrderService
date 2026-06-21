package andrey.dev.orderservice.entity.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderItemDto {

    private Long id;
    private Long itemId;
    private String itemName;
    private BigDecimal itemPrice;
    private Long quantity;
    private BigDecimal totalPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
