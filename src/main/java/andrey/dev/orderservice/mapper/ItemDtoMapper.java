package andrey.dev.orderservice.mapper;

import andrey.dev.orderservice.entity.Item;
import andrey.dev.orderservice.entity.dto.ItemDto;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ItemDtoMapper {

    ItemDto toItemDto(Item item);
}
