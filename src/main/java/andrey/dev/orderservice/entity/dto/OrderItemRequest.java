package andrey.dev.orderservice.entity.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class OrderItemRequest {

    @NotNull()
    private Long itemId;

    @NotNull()
    @Positive()
    private Long quantity;

}
