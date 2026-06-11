package andrey.dev.orderservice.service;

import andrey.dev.orderservice.entity.Item;
import andrey.dev.orderservice.entity.Order;
import andrey.dev.orderservice.entity.OrderItem;
import andrey.dev.orderservice.entity.dto.OrderDto;
import andrey.dev.orderservice.entity.dto.OrderItemRequest;
import andrey.dev.orderservice.entity.dto.OrderRequest;
import andrey.dev.orderservice.entity.dto.UserResponse;
import andrey.dev.orderservice.enums.Status;
import andrey.dev.orderservice.exception.exceptions.BusinessException;
import andrey.dev.orderservice.exception.exceptions.ItemNotFoundException;
import andrey.dev.orderservice.exception.exceptions.OrderAccessDeniedException;
import andrey.dev.orderservice.exception.exceptions.OrderNotFoundException;
import andrey.dev.orderservice.mapper.OrderDtoMapper;
import andrey.dev.orderservice.repository.ItemRepository;
import andrey.dev.orderservice.repository.OrderItemRepository;
import andrey.dev.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private OrderDtoMapper orderDtoMapper;

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private UserClientService userClientService;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    private void mockSecurityContext(Long userId) {
        lenient().doReturn(authentication).when(securityContext).getAuthentication();
        lenient().doReturn(userId).when(authentication).getPrincipal();

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        lenient().doReturn(authorities).when(authentication).getAuthorities();
    }

    private void mockSecurityContext(Long userId, String role) {
        lenient().doReturn(authentication).when(securityContext).getAuthentication();
        lenient().doReturn(userId).when(authentication).getPrincipal();

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()));
        lenient().doReturn(authorities).when(authentication).getAuthorities();
    }

    @Test
    void shouldCreateOrderSuccessfully() {
        Long userId = 1L;
        mockSecurityContext(userId);

        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setItemId(1L);
        itemRequest.setQuantity(2L);

        OrderRequest request = new OrderRequest();
        request.setItems(List.of(itemRequest));

        Item item = new Item();
        item.setId(1L);
        item.setPrice(BigDecimal.valueOf(100));

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);

        Order savedOrder = new Order();
        savedOrder.setId(1L);

        OrderDto expectedDto = new OrderDto();
        expectedDto.setId(1L);

        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
        when(orderDtoMapper.toResponse(savedOrder)).thenReturn(expectedDto);

        OrderDto result = orderService.createOrder(request);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void shouldThrowItemNotFoundExceptionWhenItemNotFound() {
        Long userId = 1L;
        mockSecurityContext(userId);

        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setItemId(999L);
        itemRequest.setQuantity(1L);

        OrderRequest request = new OrderRequest();
        request.setItems(List.of(itemRequest));

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);

        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(itemRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ItemNotFoundException.class, () -> orderService.createOrder(request));
    }

    @Test
    void shouldReturnOrderWhenExistsAndUserIsOwner() {
        Long userId = 1L;
        Long orderId = 1L;
        mockSecurityContext(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(userId);
        order.setDeleted(false);

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);

        OrderDto expectedDto = new OrderDto();
        expectedDto.setId(orderId);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));
        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(orderDtoMapper.toResponse(order)).thenReturn(expectedDto);

        OrderDto result = orderService.getOrderById(orderId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(orderId);
    }

    @Test
    void shouldThrowOrderNotFoundExceptionWhenOrderNotFound() {
        Long orderId = 999L;

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> orderService.getOrderById(orderId));

        verify(orderRepository).findByIdAndDeletedFalse(orderId);
        verifyNoInteractions(userClientService);
        verifyNoInteractions(orderDtoMapper);
    }

    @Test
    void shouldThrowOrderAccessDeniedExceptionWhenUserIsNotOwner() {
        Long currentUserId = 1L;
        Long orderOwnerId = 2L;
        Long orderId = 1L;
        mockSecurityContext(currentUserId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(orderOwnerId);
        order.setDeleted(false);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));

        assertThrows(OrderAccessDeniedException.class, () -> orderService.getOrderById(orderId));
    }

    @Test
    void shouldReturnMyOrders() {
        Long userId = 1L;
        mockSecurityContext(userId);

        Order order1 = new Order();
        order1.setId(1L);
        order1.setUserId(userId);

        Order order2 = new Order();
        order2.setId(2L);
        order2.setUserId(userId);

        List<Order> orders = List.of(order1, order2);
        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);

        OrderDto dto1 = new OrderDto();
        dto1.setId(1L);
        OrderDto dto2 = new OrderDto();
        dto2.setId(2L);

        when(orderRepository.findByUserIdAndDeletedFalse(userId)).thenReturn(orders);
        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(orderDtoMapper.toResponse(order1)).thenReturn(dto1);
        when(orderDtoMapper.toResponse(order2)).thenReturn(dto2);

        List<OrderDto> result = orderService.getMyOrders();

        assertThat(result).isNotNull();
        assertThat(result.size()).isEqualTo(2);
    }

    @Test
    void shouldUpdateOrderStatusWhenUserIsOwner() {
        Long userId = 1L;
        Long orderId = 1L;
        mockSecurityContext(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(userId);
        order.setStatus(Status.PENDING);

        Order updatedOrder = new Order();
        updatedOrder.setId(orderId);
        updatedOrder.setUserId(userId);
        updatedOrder.setStatus(Status.CONFIRMED);

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);
        userResponse.setEmail("test@example.com");

        OrderDto expectedDto = new OrderDto();
        expectedDto.setId(orderId);
        expectedDto.setStatus(Status.CONFIRMED);
        expectedDto.setUser(userResponse);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));
        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(orderRepository.save(any(Order.class))).thenReturn(updatedOrder);
        when(orderDtoMapper.toResponse(updatedOrder)).thenReturn(expectedDto);

        OrderDto result = orderService.updateOrderStatus(orderId, Status.CONFIRMED);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(orderId);
        assertThat(result.getStatus()).isEqualTo(Status.CONFIRMED);
        assertThat(result.getUser()).isEqualTo(userResponse);

        verify(orderRepository).findByIdAndDeletedFalse(orderId);
        verify(orderRepository).save(order);
        verify(orderDtoMapper).toResponse(updatedOrder);
        verify(userClientService).getUserById(userId);
    }

    @Test
    void shouldAddItemToOrderSuccessfully() {
        Long userId = 1L;
        Long orderId = 1L;
        Long itemId = 1L;
        Long quantity = 2L;
        mockSecurityContext(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(userId);
        order.setStatus(Status.PENDING);

        Item item = new Item();
        item.setId(itemId);
        item.setPrice(BigDecimal.valueOf(100));

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);

        OrderDto expectedDto = new OrderDto();
        expectedDto.setId(orderId);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));
        when(itemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(orderItemRepository.findByOrderIdAndItemId(orderId, itemId)).thenReturn(Optional.empty());
        when(orderItemRepository.save(any(OrderItem.class))).thenReturn(new OrderItem());
        when(orderItemRepository.findByOrderIdWithItems(orderId)).thenReturn(List.of());
        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(orderDtoMapper.toResponse(any(Order.class))).thenReturn(expectedDto);

        OrderDto result = orderService.addItemToOrder(orderId, itemId, quantity);

        assertThat(result).isNotNull();
        verify(orderItemRepository).save(any(OrderItem.class));
    }

    @Test
    void shouldThrowBusinessExceptionWhenOrderNotPendingForAddItem() {
        Long userId = 1L;
        Long orderId = 1L;
        mockSecurityContext(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(1L);
        order.setStatus(Status.CONFIRMED);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));

        assertThrows(BusinessException.class, () -> orderService.addItemToOrder(orderId, 1L, 2L));
    }

    @Test
    void shouldUpdateItemQuantitySuccessfully() {
        Long userId = 1L;
        Long orderId = 1L;
        Long itemId = 1L;
        Long quantity = 5L;
        mockSecurityContext(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(userId);
        order.setStatus(Status.PENDING);

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);

        OrderDto expectedDto = new OrderDto();
        expectedDto.setId(orderId);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));
        when(orderItemRepository.updateQuantity(orderId, itemId, quantity)).thenReturn(1);
        when(orderItemRepository.findByOrderIdWithItems(orderId)).thenReturn(List.of());
        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(orderDtoMapper.toResponse(any(Order.class))).thenReturn(expectedDto);

        OrderDto result = orderService.updateItemQuantity(orderId, itemId, quantity);

        assertThat(result).isNotNull();
    }

    @Test
    void shouldRemoveItemFromOrderSuccessfully() {
        Long userId = 1L;
        Long orderId = 1L;
        Long itemId = 1L;
        mockSecurityContext(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(userId);
        order.setStatus(Status.PENDING);

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);

        OrderDto expectedDto = new OrderDto();
        expectedDto.setId(orderId);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderIdWithItems(orderId)).thenReturn(List.of());
        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(orderDtoMapper.toResponse(any(Order.class))).thenReturn(expectedDto);

        OrderDto result = orderService.removeItemFromOrder(orderId, itemId);

        assertThat(result).isNotNull();
        verify(orderItemRepository).deleteByOrderIdAndItemId(orderId, itemId);
    }

    @Test
    void shouldDeleteOrderWhenUserIsOwner() {
        Long userId = 1L;
        Long orderId = 1L;
        mockSecurityContext(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(userId);
        order.setDeleted(false);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));

        orderService.deleteOrder(orderId);

        verify(orderRepository).softDelete(orderId);
    }

    @Test
    void shouldThrowOrderAccessDeniedExceptionWhenDeletingNotOwnOrder() {
        Long currentUserId = 1L;
        Long orderOwnerId = 2L;
        Long orderId = 1L;
        mockSecurityContext(currentUserId);

        Order order = new Order();
        order.setId(orderId);
        order.setUserId(orderOwnerId);
        order.setDeleted(false);

        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));

        assertThrows(OrderAccessDeniedException.class, () -> orderService.deleteOrder(orderId));
    }

    @Test
    void shouldReturnAllOrdersWhenAdmin() {
        Long userId = 1L;
        mockSecurityContext(userId, "admin");
        Pageable pageable = PageRequest.of(0, 10);
        Order order = new Order();
        order.setId(1L);
        order.setUserId(2L);
        Page<Order> orderPage = new PageImpl<>(List.of(order), pageable, 1);

        UserResponse userResponse = new UserResponse();
        userResponse.setId(2L);

        OrderDto expectedDto = new OrderDto();
        expectedDto.setId(1L);

        when(orderRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(orderPage);
        when(userClientService.getUserById(2L)).thenReturn(userResponse);
        when(orderDtoMapper.toResponse(order)).thenReturn(expectedDto);
        when(orderDtoMapper.toItemResponseList(order.getOrderItems())).thenReturn(List.of());

        Page<OrderDto> result = orderService.getAllOrders(null, null, null, pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent().size()).isEqualTo(1);
        verify(orderRepository).findAll(any(Specification.class), eq(pageable));
    }

}