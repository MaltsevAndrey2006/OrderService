package andrey.dev.orderservice.service;

import andrey.dev.orderservice.entity.Item;
import andrey.dev.orderservice.entity.Order;
import andrey.dev.orderservice.entity.OrderItem;
import andrey.dev.orderservice.entity.dto.OrderDto;
import andrey.dev.orderservice.entity.dto.OrderItemRequest;
import andrey.dev.orderservice.entity.dto.OrderRequest;
import andrey.dev.orderservice.entity.dto.UserResponse;
import andrey.dev.orderservice.enums.Status;
import andrey.dev.orderservice.mapper.OrderDtoMapper;
import andrey.dev.orderservice.repository.ItemRepository;
import andrey.dev.orderservice.repository.OrderItemRepository;
import andrey.dev.orderservice.repository.OrderRepository;
import andrey.dev.orderservice.repository.OrderSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderDtoMapper orderDtoMapper;
    private final ItemRepository itemRepository;

    private final UserClientService userClientService;

    private Long getCurrentUserId() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private String getCurrentUserRole() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream()
                .findFirst()
                .map(auth -> auth.getAuthority().replace("ROLE_", ""))
                .orElse("USER");
    }

    @Transactional
    public OrderDto createOrder(OrderRequest request) {
        Order order = new Order();
        Long userId = getCurrentUserId();

        UserResponse userResponse = userClientService.getUserById(userId);
        order.setUserId(userId);
        order.setStatus(Status.PENDING);
        order.setDeleted(false);

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (OrderItemRequest req : request.getItems()) {
            Item item = itemRepository.findById(req.getItemId()).orElseThrow(() -> new RuntimeException("Item not found: " + req.getItemId()));

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setItem(item);
            orderItem.setQuantity(req.getQuantity());
            orderItems.add(orderItem);

            total = total.add(item.getPrice().multiply(BigDecimal.valueOf(req.getQuantity())));
        }

        order.setTotalPrice(total);
        order.setOrderItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        OrderDto response = orderDtoMapper.toResponse(savedOrder);
        response.setUser(userResponse);

        return response;
    }

    public OrderDto getOrderById(Long id) {

        Order order = orderRepository.findByIdAndDeletedFalse(id).orElseThrow(() -> new RuntimeException("Order not found"));

        Long userId = getCurrentUserId();
        if (!Objects.equals(userId, order.getUserId()) && !getCurrentUserRole().equals("ADMIN")) {
            throw new RuntimeException("You dont have orders with user id " + userId);
        }
        UserResponse userResponse = userClientService.getUserById(order.getUserId());


        OrderDto response = orderDtoMapper.toResponse(order);
        response.setUser(userResponse);

        return response;
    }

    public Page<OrderDto> getAllOrders(Status status, LocalDateTime start, LocalDateTime end, Pageable pageable) {

        if (!getCurrentUserRole().equals("ADMIN")) {
            throw new RuntimeException("You are not admin");
        }

        List<Specification<Order>> specs = new ArrayList<>();

        if (status != null) {
            specs.add(OrderSpecifications.filterByStatus(status));
        }

        if (start != null || end != null) {
            specs.add(OrderSpecifications.createdAtBetween(start, end));
        }

        Specification<Order> spec = Specification.allOf(specs);

        return orderRepository.findAll(spec, pageable).map(orderDtoMapper::toResponse);
    }

    public List<OrderDto> getMyOrders() {
        Long userId = getCurrentUserId();

        List<Order> orders = orderRepository.findByUserIdAndDeletedFalse(userId);
        UserResponse userInfo = userClientService.getUserById(userId);

        return orders.stream()
                .map(order -> {
                    OrderDto response = orderDtoMapper.toResponse(order);
                    response.setUser(userInfo);
                    return response;
                })
                .toList();
    }

    @Transactional
    public OrderDto updateOrderStatus(Long id, Status newStatus) {
        Long userId = getCurrentUserId();

        Order order = orderRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if (!Objects.equals(userId, order.getUserId()) && !getCurrentUserRole().equals("ADMIN")) {
            throw new RuntimeException("You dont have orders with user id " + userId);
        }

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("You can only update your own orders");
        }

        order.setStatus(newStatus);
        Order updatedOrder = orderRepository.save(order);

        UserResponse userInfo = userClientService.getUserById(userId);

        OrderDto response = orderDtoMapper.toResponse(updatedOrder);
        response.setUser(userInfo);

        return response;
    }

    @Transactional
    public OrderDto addItemToOrder(Long orderId, Long itemId, Long quantity) {

        Long userId = getCurrentUserId();

        Order order = orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        if (!order.getUserId().equals(userId) && !Objects.equals(userId, order.getUserId()) && !getCurrentUserRole().equals("ADMIN")) {
            throw new RuntimeException("You can only modify your own orders");
        }

        if (order.getStatus() != Status.PENDING) {
            throw new RuntimeException("Cannot modify order that is not in PENDING status");
        }

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found: " + itemId));

        var existingOpt = orderItemRepository.findByOrderIdAndItemId(orderId, itemId);

        if (existingOpt.isPresent()) {
            OrderItem existing = existingOpt.get();
            existing.setQuantity(existing.getQuantity() + quantity);
            orderItemRepository.save(existing);
        } else {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setItem(item);
            orderItem.setQuantity(quantity);
            orderItemRepository.save(orderItem);
            order.getOrderItems().add(orderItem);
        }

        recalculateOrderTotal(order);

        return getOrderById(orderId);
    }

    private void recalculateOrderTotal(Order order) {
        List<OrderItem> items = orderItemRepository.findByOrderIdWithItems(order.getId());

        BigDecimal total = items.stream()
                .map(oi -> oi.getItem().getPrice()
                        .multiply(BigDecimal.valueOf(oi.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        order.setTotalPrice(total);
        orderRepository.save(order);
    }

    @Transactional
    public OrderDto updateItemQuantity(Long orderId, Long itemId, Long quantity) {
        Long userId = getCurrentUserId();

        Order order = orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("You can only modify your own orders");
        }

        if (order.getStatus() != Status.PENDING) {
            throw new RuntimeException("Cannot modify order that is not in PENDING status");
        }

        if (quantity <= 0) {
            return removeItemFromOrder(orderId, itemId);
        }

        orderItemRepository.updateQuantity(orderId, itemId, quantity);
        recalculateOrderTotal(order);

        return getOrderById(orderId);
    }

    @Transactional
    public OrderDto removeItemFromOrder(Long orderId, Long itemId) {
        Long userId = getCurrentUserId();

        Order order = orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("You can only modify your own orders");
        }

        orderItemRepository.deleteByOrderIdAndItemId(orderId, itemId);
        recalculateOrderTotal(order);

        return getOrderById(orderId);
    }

    @Transactional
    public void deleteOrder(Long id) {
        Long userId = getCurrentUserId();

        Order order = orderRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if (!order.getUserId().equals(userId) && !Objects.equals(userId, order.getUserId()) && !getCurrentUserRole().equals("ADMIN")) {
            throw new RuntimeException("You can only delete your own orders");
        }

        orderRepository.softDelete(id);
    }
}
