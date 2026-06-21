package andrey.dev.orderservice.service;

import andrey.dev.orderservice.entity.Item;
import andrey.dev.orderservice.entity.dto.ItemDto;
import andrey.dev.orderservice.entity.dto.ItemRequest;
import andrey.dev.orderservice.exception.exceptions.ItemNotFoundException;
import andrey.dev.orderservice.mapper.ItemDtoMapper;
import andrey.dev.orderservice.mapper.ItemRequestMapper;
import andrey.dev.orderservice.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ItemService {

    private final ItemRepository itemRepository;
    private final ItemDtoMapper itemDtoMapper;
    private final ItemRequestMapper itemRequestMapper;

    @Transactional
    public ItemDto createItem(ItemRequest itemRequest) {
        Item item = itemRequestMapper.toItem(itemRequest);
        return itemDtoMapper.toItemDto(itemRepository.save(item));
    }

    public ItemDto getItemById(Long id) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new ItemNotFoundException(id));
        return itemDtoMapper.toItemDto(item);
    }

    public Page<ItemDto> getAllItems(Pageable pageable) {
        Page<Item> itemPage = itemRepository.findAll(pageable);
        return itemPage.map(itemDtoMapper::toItemDto);
    }

    @Transactional
    public ItemDto updateItem(Long id, ItemRequest request) {

        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new ItemNotFoundException(id));
        item.setName(request.getName());
        item.setPrice(request.getPrice());
        Item updatedItem = itemRepository.save(item);

        return itemDtoMapper.toItemDto(updatedItem);
    }

    @Transactional
    public ItemDto updateItemPrice(Long id, BigDecimal price) {

        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new ItemNotFoundException(id));

        item.setPrice(price);
        Item updatedItem = itemRepository.save(item);

        return itemDtoMapper.toItemDto(updatedItem);
    }

    @Transactional
    public void deleteItem(Long id) {

        if (!itemRepository.existsById(id)) {
            throw new ItemNotFoundException(id);
        }

        itemRepository.deleteById(id);
    }

}
