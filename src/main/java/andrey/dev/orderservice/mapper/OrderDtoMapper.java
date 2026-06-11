package andrey.dev.orderservice.mapper;

import andrey.dev.orderservice.entity.Order;
import andrey.dev.orderservice.entity.OrderItem;
import andrey.dev.orderservice.entity.dto.OrderDto;
import andrey.dev.orderservice.entity.dto.OrderItemDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.math.BigDecimal;
import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrderDtoMapper {

    OrderDto toResponse(Order order);

    List<OrderItemDto> toItemResponseList(List<OrderItem> orderItems);

    @Mapping(target = "itemId", source = "item.id")
    @Mapping(target = "itemName", source = "item.name")
    @Mapping(target = "itemPrice", source = "item.price")
    @Mapping(target = "totalPrice", expression = "java(calculateTotalPrice(orderItem))")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedAt", source = "updatedAt")
    OrderItemDto toItemResponse(OrderItem orderItem);

    default BigDecimal calculateTotalPrice(OrderItem orderItem) {
        if (orderItem.getItem() != null && orderItem.getQuantity() != null) {
            return orderItem.getItem().getPrice()
                    .multiply(BigDecimal.valueOf(orderItem.getQuantity()));
        }
        return BigDecimal.ZERO;
    }
}
