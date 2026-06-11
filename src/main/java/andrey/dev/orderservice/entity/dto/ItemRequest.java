package andrey.dev.orderservice.entity.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ItemRequest {
    @NotBlank()
    @Size(min = 2, max = 100)
    private String name;

    @NotNull()
    @Positive()
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

}
