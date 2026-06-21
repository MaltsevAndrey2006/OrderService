package andrey.dev.orderservice.entity.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class OrderRequest {
    @NotNull
    private List<OrderItemRequest> items;
}
