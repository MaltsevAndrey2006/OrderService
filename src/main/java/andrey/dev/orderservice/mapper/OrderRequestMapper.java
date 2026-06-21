package andrey.dev.orderservice.mapper;

import andrey.dev.orderservice.entity.Order;
import andrey.dev.orderservice.entity.dto.OrderRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderRequestMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "orderItems", ignore = true)
    Order toOrder(OrderRequest orderRequest);

}
