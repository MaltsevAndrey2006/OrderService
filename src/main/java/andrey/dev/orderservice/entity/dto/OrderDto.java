package andrey.dev.orderservice.entity.dto;

import andrey.dev.orderservice.enums.Status;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDto {

    private Long id;
    private Long userId;
    private BigDecimal totalPrice;
    private Boolean deleted;
    private Status status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UserResponse user;
    private List<OrderItemDto> items;
}
