package andrey.dev.orderservice.service;

import andrey.dev.orderservice.entity.Item;
import andrey.dev.orderservice.entity.dto.ItemDto;
import andrey.dev.orderservice.entity.dto.ItemRequest;
import andrey.dev.orderservice.exception.exceptions.ItemNotFoundException;
import andrey.dev.orderservice.mapper.ItemDtoMapper;
import andrey.dev.orderservice.mapper.ItemRequestMapper;
import andrey.dev.orderservice.repository.ItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private ItemDtoMapper itemDtoMapper;

    @Mock
    private ItemRequestMapper itemRequestMapper;

    @InjectMocks
    private ItemService itemService;

    @Test
    void shouldCreateItemSuccessfully() {
        ItemRequest request = new ItemRequest();
        request.setName("Test Item");
        request.setPrice(BigDecimal.valueOf(99.99));

        Item item = new Item();
        item.setName("Test Item");
        item.setPrice(BigDecimal.valueOf(99.99));

        Item savedItem = new Item();
        savedItem.setId(1L);
        savedItem.setName("Test Item");
        savedItem.setPrice(BigDecimal.valueOf(99.99));

        ItemDto expectedDto = new ItemDto();
        expectedDto.setId(1L);
        expectedDto.setName("Test Item");
        expectedDto.setPrice(BigDecimal.valueOf(99.99));

        when(itemRequestMapper.toItem(request)).thenReturn(item);
        when(itemRepository.save(item)).thenReturn(savedItem);
        when(itemDtoMapper.toItemDto(savedItem)).thenReturn(expectedDto);

        ItemDto result = itemService.createItem(request);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Test Item");
        assertThat(result.getPrice()).isEqualTo(BigDecimal.valueOf(99.99));

        verify(itemRequestMapper).toItem(request);
        verify(itemRepository).save(item);
        verify(itemDtoMapper).toItemDto(savedItem);
    }

    @Test
    void shouldCreateItemWithMinimalFields() {
        ItemRequest request = new ItemRequest();
        request.setName("Min");
        request.setPrice(BigDecimal.valueOf(0.01));

        Item item = new Item();
        item.setName("Min");
        item.setPrice(BigDecimal.valueOf(0.01));

        Item savedItem = new Item();
        savedItem.setId(2L);
        savedItem.setName("Min");
        savedItem.setPrice(BigDecimal.valueOf(0.01));

        ItemDto expectedDto = new ItemDto();
        expectedDto.setId(2L);
        expectedDto.setName("Min");
        expectedDto.setPrice(BigDecimal.valueOf(0.01));

        when(itemRequestMapper.toItem(request)).thenReturn(item);
        when(itemRepository.save(item)).thenReturn(savedItem);
        when(itemDtoMapper.toItemDto(savedItem)).thenReturn(expectedDto);

        ItemDto result = itemService.createItem(request);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getName()).isEqualTo("Min");
    }

    @Test
    void shouldGetItemByIdSuccessfully() {
        Long itemId = 1L;

        Item item = new Item();
        item.setId(itemId);
        item.setName("Test Item");
        item.setPrice(BigDecimal.valueOf(99.99));

        ItemDto expectedDto = new ItemDto();
        expectedDto.setId(itemId);
        expectedDto.setName("Test Item");
        expectedDto.setPrice(BigDecimal.valueOf(99.99));

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(itemDtoMapper.toItemDto(item)).thenReturn(expectedDto);

        ItemDto result = itemService.getItemById(itemId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(itemId);
        assertThat(result.getName()).isEqualTo("Test Item");

        verify(itemRepository).findById(itemId);
        verify(itemDtoMapper).toItemDto(item);
    }

    @Test
    void shouldThrowItemNotFoundExceptionWhenItemNotFound() {
        Long itemId = 999L;

        when(itemRepository.findById(itemId)).thenReturn(Optional.empty());

        assertThrows(ItemNotFoundException.class, () -> itemService.getItemById(itemId));

        verify(itemRepository).findById(itemId);
        verifyNoInteractions(itemDtoMapper);
    }

    @Test
    void shouldGetAllItemsSuccessfully() {
        Pageable pageable = PageRequest.of(0, 10);

        Item item1 = new Item();
        item1.setId(1L);
        item1.setName("Item 1");
        item1.setPrice(BigDecimal.valueOf(10.00));

        Item item2 = new Item();
        item2.setId(2L);
        item2.setName("Item 2");
        item2.setPrice(BigDecimal.valueOf(20.00));

        List<Item> items = List.of(item1, item2);
        Page<Item> itemPage = new PageImpl<>(items, pageable, items.size());

        ItemDto dto1 = new ItemDto();
        dto1.setId(1L);
        dto1.setName("Item 1");
        dto1.setPrice(BigDecimal.valueOf(10.00));

        ItemDto dto2 = new ItemDto();
        dto2.setId(2L);
        dto2.setName("Item 2");
        dto2.setPrice(BigDecimal.valueOf(20.00));

        when(itemRepository.findAll(pageable)).thenReturn(itemPage);
        when(itemDtoMapper.toItemDto(item1)).thenReturn(dto1);
        when(itemDtoMapper.toItemDto(item2)).thenReturn(dto2);

        Page<ItemDto> result = itemService.getAllItems(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent().size()).isEqualTo(2);
        assertThat(result.getContent().get(0).getId()).isEqualTo(1L);
        assertThat(result.getContent().get(1).getId()).isEqualTo(2L);

        verify(itemRepository).findAll(pageable);
        verify(itemDtoMapper, times(2)).toItemDto(any(Item.class));
    }

    @Test
    void shouldGetEmptyPageWhenNoItems() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Item> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(itemRepository.findAll(pageable)).thenReturn(emptyPage);

        Page<ItemDto> result = itemService.getAllItems(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent().size()).isEqualTo(0);

        verify(itemRepository).findAll(pageable);
        verifyNoInteractions(itemDtoMapper);
    }

    @Test
    void shouldUpdateItemSuccessfully() {
        Long itemId = 1L;

        ItemRequest request = new ItemRequest();
        request.setName("Updated Item");
        request.setPrice(BigDecimal.valueOf(149.99));

        Item existingItem = new Item();
        existingItem.setId(itemId);
        existingItem.setName("Old Item");
        existingItem.setPrice(BigDecimal.valueOf(99.99));

        Item updatedItem = new Item();
        updatedItem.setId(itemId);
        updatedItem.setName("Updated Item");
        updatedItem.setPrice(BigDecimal.valueOf(149.99));

        ItemDto expectedDto = new ItemDto();
        expectedDto.setId(itemId);
        expectedDto.setName("Updated Item");
        expectedDto.setPrice(BigDecimal.valueOf(149.99));

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(existingItem));
        when(itemRepository.save(existingItem)).thenReturn(updatedItem);
        when(itemDtoMapper.toItemDto(updatedItem)).thenReturn(expectedDto);

        ItemDto result = itemService.updateItem(itemId, request);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(itemId);
        assertThat(result.getName()).isEqualTo("Updated Item");
        assertThat(result.getPrice()).isEqualTo(BigDecimal.valueOf(149.99));

        verify(itemRepository).findById(itemId);
        verify(itemRepository).save(existingItem);
        verify(itemDtoMapper).toItemDto(updatedItem);
    }

    @Test
    void shouldThrowItemNotFoundExceptionWhenUpdatingNonExistentItem() {
        Long itemId = 999L;

        ItemRequest request = new ItemRequest();
        request.setName("Updated Item");
        request.setPrice(BigDecimal.valueOf(149.99));

        when(itemRepository.findById(itemId)).thenReturn(Optional.empty());

        assertThrows(ItemNotFoundException.class, () -> itemService.updateItem(itemId, request));

        verify(itemRepository).findById(itemId);
        verify(itemRepository, never()).save(any());
        verifyNoInteractions(itemDtoMapper);
    }

    @Test
    void shouldUpdateItemPriceSuccessfully() {
        Long itemId = 1L;
        BigDecimal newPrice = BigDecimal.valueOf(199.99);

        Item existingItem = new Item();
        existingItem.setId(itemId);
        existingItem.setName("Test Item");
        existingItem.setPrice(BigDecimal.valueOf(99.99));

        Item updatedItem = new Item();
        updatedItem.setId(itemId);
        updatedItem.setName("Test Item");
        updatedItem.setPrice(newPrice);

        ItemDto expectedDto = new ItemDto();
        expectedDto.setId(itemId);
        expectedDto.setName("Test Item");
        expectedDto.setPrice(newPrice);

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(existingItem));
        when(itemRepository.save(existingItem)).thenReturn(updatedItem);
        when(itemDtoMapper.toItemDto(updatedItem)).thenReturn(expectedDto);

        ItemDto result = itemService.updateItemPrice(itemId, newPrice);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(itemId);
        assertThat(result.getPrice()).isEqualTo(newPrice);

        verify(itemRepository).findById(itemId);
        verify(itemRepository).save(existingItem);
        verify(itemDtoMapper).toItemDto(updatedItem);
    }

    @Test
    void shouldThrowItemNotFoundExceptionWhenUpdatingPriceOfNonExistentItem() {
        Long itemId = 999L;
        BigDecimal newPrice = BigDecimal.valueOf(199.99);

        when(itemRepository.findById(itemId)).thenReturn(Optional.empty());

        assertThrows(ItemNotFoundException.class, () -> itemService.updateItemPrice(itemId, newPrice));

        verify(itemRepository).findById(itemId);
        verify(itemRepository, never()).save(any());
    }

    @Test
    void shouldUpdateItemPriceWithZero() {
        Long itemId = 1L;
        BigDecimal newPrice = BigDecimal.valueOf(0);

        Item existingItem = new Item();
        existingItem.setId(itemId);
        existingItem.setPrice(BigDecimal.valueOf(99.99));

        Item updatedItem = new Item();
        updatedItem.setId(itemId);
        updatedItem.setPrice(newPrice);

        ItemDto expectedDto = new ItemDto();
        expectedDto.setId(itemId);
        expectedDto.setPrice(newPrice);

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(existingItem));
        when(itemRepository.save(existingItem)).thenReturn(updatedItem);
        when(itemDtoMapper.toItemDto(updatedItem)).thenReturn(expectedDto);

        ItemDto result = itemService.updateItemPrice(itemId, newPrice);

        assertThat(result).isNotNull();
        assertThat(result.getPrice()).isEqualTo(BigDecimal.valueOf(0));
    }

    @Test
    void shouldDeleteItemSuccessfully() {
        Long itemId = 1L;

        when(itemRepository.existsById(itemId)).thenReturn(true);
        doNothing().when(itemRepository).deleteById(itemId);

        itemService.deleteItem(itemId);

        verify(itemRepository).existsById(itemId);
        verify(itemRepository).deleteById(itemId);
    }

    @Test
    void shouldThrowItemNotFoundExceptionWhenDeletingNonExistentItem() {
        Long itemId = 999L;

        when(itemRepository.existsById(itemId)).thenReturn(false);

        assertThrows(ItemNotFoundException.class, () -> itemService.deleteItem(itemId));

        verify(itemRepository).existsById(itemId);
        verify(itemRepository, never()).deleteById(any());
    }

    @Test
    void shouldUpdateItemWithSameData() {
        Long itemId = 1L;

        ItemRequest request = new ItemRequest();
        request.setName("Same Item");
        request.setPrice(BigDecimal.valueOf(99.99));

        Item existingItem = new Item();
        existingItem.setId(itemId);
        existingItem.setName("Same Item");
        existingItem.setPrice(BigDecimal.valueOf(99.99));

        ItemDto expectedDto = new ItemDto();
        expectedDto.setId(itemId);
        expectedDto.setName("Same Item");
        expectedDto.setPrice(BigDecimal.valueOf(99.99));

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(existingItem));
        when(itemRepository.save(existingItem)).thenReturn(existingItem);
        when(itemDtoMapper.toItemDto(existingItem)).thenReturn(expectedDto);

        ItemDto result = itemService.updateItem(itemId, request);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Same Item");
        assertThat(result.getPrice()).isEqualTo(BigDecimal.valueOf(99.99));
    }
}