package andrey.dev.orderservice.integration;

import andrey.dev.orderservice.entity.Item;
import andrey.dev.orderservice.entity.Order;
import andrey.dev.orderservice.entity.OrderItem;
import andrey.dev.orderservice.entity.dto.OrderItemRequest;
import andrey.dev.orderservice.entity.dto.OrderRequest;
import andrey.dev.orderservice.entity.dto.UserResponse;
import andrey.dev.orderservice.enums.Status;
import andrey.dev.orderservice.repository.ItemRepository;
import andrey.dev.orderservice.repository.OrderItemRepository;
import andrey.dev.orderservice.repository.OrderRepository;
import andrey.dev.orderservice.service.UserClientService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
public class OrderControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");

        registry.add("jwt.public-key", () -> "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEApw5dWa07cGpJTTaWKTa4SMBAeMN72yolL6iXU1UrcLR/RQL9NgZW82tsnwKhSBh6Tv6VUdlSinChactldvqO18fRdnji7I9z4I3XcjZ3C7w5e2CC+acDxQK+2p8bs5Y/YdAp2ZJk1NPgYR8i1fa0JStEV4xxBwSldyfbywpOYOoiaQcG4C/n/+axqpyAaajSycQRgCGuSO9a1/JxoRN2prGPanfcFGpGxVB5HA7k1hIVmXMkVgyujpRddVgHrANe92R0zDHwNbaT9dgBjFX9MrGYufTOCafZWKv4GVUrr1ZGEwcAhlM+FBNMes7HBYMHcgbHx8hBen7+PpedgEEV5wIDAQAB");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private ItemRepository itemRepository;

    @MockBean
    private UserClientService userClientService;

    private String adminToken;
    private String userToken;
    private Long adminId = 1L;
    private Long userId = 2L;
    private Item testItem;

    private static final String PRIVATE_KEY_PEM = "MIIEvgIBADANBgkqhkiG9w0BAQEFAASCBKgwggSkAgEAAoIBAQCnDl1ZrTtwaklNNpYpNrhIwEB4w3vbKiUvqJdTVStwtH9FAv02Blbza2yfAqFIGHpO/pVR2VKKcKFpy2V2+o7Xx9F2eOLsj3PgjddyNncLvDl7YIL5pwPFAr7anxuzlj9h0CnZkmTU0+BhHyLV9rQlK0RXjHEHBKV3J9vLCk5g6iJpBwbgL+f/5rGqnIBpqNLJxBGAIa5I71rX8nGhE3amsY9qd9wUakbFUHkcDuTWEhWZcyRWDK6OlF11WAesA173ZHTMMfA1tpP12AGMVf0ysZi59M4Jp9lYq/gZVSuvVkYTBwCGUz4UE0x6zscFgwdyBsfHyEF6fv4+l52AQRXnAgMBAAECggEAFKhKEtTBDN2XwtyFJQOHNjfPwR8rKabEgmgujjdx77XiJv5/oTaXefJGtEL2/ptIRIxmmoBtHIFg9FwaZ+QD1dr3o9a++NGkWpgvlAf4IJNd6Eu+5nAonyv/vbj/C+4AWHANPMJFhavNizT2cc7X5+C5yrmrIFsKuvlKzIixuHoH3RTpUD6vJzB7Jyzlb02/ZcdPgpwS5DowKoNoh4JubU1b6G3KK0Qm2BvzvvVsbgf/e9s0+OuZotcS4SmVLXHncFSi1YxqSo6b010z4HQ3+bzyRkO/+GpBwHYHy3jABezGwHCxBwrj74OsN2e3oUSa6vewoE5D6OKWhQtN6szgQQKBgQDnxIPkc5Y29C52GGmLy+Kf5MjztdSXY5BHJbWEHHYfX7N/+u6MIMJ4gRvCaN9IE7QJzBmUFckdbZt45rQgzkZ4XzupeTTYXgvlqbjR7L0WSMud77waP7M09SsRfUYem0O5jy9IhEmJhNaPrxV2IQtN8xElbpOHERnvN6OpHSR0hQKBgQC4hcht0rJ6BWnRMGWbBcrJ6A3nJKjnYEhyUNR15EzKRVtGF4m8VUGkbxQ+kYm5daeqIeyeBRxQvF6OX78/WNbGroWxem+T9TS208wRHnUAwU77clbUw1CP1TtlbMivnaZ98gs56WacORLr9MrIpenRxSG+58WnO3K5XlWpZAjSewKBgHXFQBgYPB6Umf9cjFWDNxd01EAzB2IeL7RXjxMgu01Z/gZsZkdCZk+Bm6+ARuWDTZsk4WKEZ3vStIwM/z8kUl7cVZ7afmXr9DOxuL7Dg5oNR5prtbPI5rFkW4w5kiX/U7y465f30L5WiAjfORKb2/iyKOZSeBjMMdeC+GD49AtZAoGBAIvcw8YSnTuGHOX1xB4T7tjJrrgT/n6aaW9UuyW87UOn/H4NW1ZIXSARHgwq7nSHrJV1b097WjIMBbPu+Rw/71PbdvTGdAp3IwStVxFmv5LZ807+JLjSbp8HJiVDpn4OheMS8tVrh15EmIYHHymlMKzSujhkn1mZ4uSEj3N8on8/AoGBAJe+Otph15eFzxQx+32pvpkMzsPmSvW8FfOpbLJ69M1koRO6Sq2TKxXkg68X7IyPB+sJrw7yKe8Hg/SX+w64Y1347MbcOxwQN9hlZE3bVFb97tntLbd/AGx61dHzvNnmjBhhK8db6f0yCzQ/wE19S3rkjCEyJpumH6FvwQ6iG1BJ";

    private PrivateKey getPrivateKey() throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(PRIVATE_KEY_PEM);
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        return keyFactory.generatePrivate(spec);
    }

    private String generateJwtToken(Long userId, String role) throws Exception {
        PrivateKey privateKey = getPrivateKey();
        Date now = new Date();
        Date expiration = new Date(now.getTime() + 3600000);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    @BeforeEach
    void setUp() throws Exception {
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        itemRepository.deleteAll();

        adminToken = generateJwtToken(adminId, "ADMIN");
        userToken = generateJwtToken(userId, "USER");

        UserResponse adminResponse = new UserResponse();
        adminResponse.setId(adminId);
        adminResponse.setEmail("admin@test.com");
        adminResponse.setName("Admin");

        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);
        userResponse.setEmail("user@test.com");
        userResponse.setName("User");

        when(userClientService.getUserById(adminId)).thenReturn(adminResponse);
        when(userClientService.getUserById(userId)).thenReturn(userResponse);
        when(userClientService.getUserById(anyLong())).thenAnswer(invocation -> {
            Long id = invocation.getArgument(0);
            UserResponse resp = new UserResponse();
            resp.setId(id);
            resp.setEmail("user" + id + "@test.com");
            resp.setName("User " + id);
            return resp;
        });

        testItem = new Item();
        testItem.setName("Test Item");
        testItem.setPrice(BigDecimal.valueOf(99.99));
        testItem = itemRepository.save(testItem);
    }

    @Test
    void shouldCreateOrder() throws Exception {
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setItemId(testItem.getId());
        itemRequest.setQuantity(2L);

        OrderRequest request = new OrderRequest();
        request.setItems(List.of(itemRequest));

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalPrice").value(199.98))
                .andExpect(jsonPath("$.user.id").value(userId))
                .andExpect(jsonPath("$.items[0].itemId").value(testItem.getId()))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void shouldGetOrderById() throws Exception {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(Status.PENDING);
        order.setTotalPrice(BigDecimal.valueOf(199.98));
        order.setDeleted(false);
        Order savedOrder = orderRepository.save(order);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(savedOrder);
        orderItem.setItem(testItem);
        orderItem.setQuantity(2L);
        orderItemRepository.save(orderItem);

        mockMvc.perform(get("/api/v1/orders/{id}", savedOrder.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedOrder.getId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.user.id").value(userId))
                .andExpect(jsonPath("$.items[0].itemId").value(testItem.getId()));
    }

    @Test
    void shouldReturn404WhenOrderNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/orders/{id}", 9999L)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetMyOrders() throws Exception {
        Order order1 = new Order();
        order1.setUserId(userId);
        order1.setStatus(Status.PENDING);
        order1.setTotalPrice(BigDecimal.valueOf(99.99));
        order1.setDeleted(false);
        orderRepository.save(order1);

        Order order2 = new Order();
        order2.setUserId(userId);
        order2.setStatus(Status.CONFIRMED);
        order2.setTotalPrice(BigDecimal.valueOf(49.99));
        order2.setDeleted(false);
        orderRepository.save(order2);

        mockMvc.perform(get("/api/v1/orders/my")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].userId").value(userId))
                .andExpect(jsonPath("$[1].userId").value(userId));
    }

    @Test
    void shouldUpdateOrderStatus() throws Exception {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(Status.PENDING);
        order.setTotalPrice(BigDecimal.valueOf(99.99));
        order.setDeleted(false);
        Order savedOrder = orderRepository.save(order);

        mockMvc.perform(patch("/api/v1/orders/{id}/status", savedOrder.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void shouldAddItemToOrder() throws Exception {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(Status.PENDING);
        order.setTotalPrice(BigDecimal.ZERO);
        order.setDeleted(false);
        Order savedOrder = orderRepository.save(order);

        mockMvc.perform(post("/api/v1/orders/{orderId}/items/{itemId}", savedOrder.getId(), testItem.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .param("quantity", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPrice").value(299.97))
                .andExpect(jsonPath("$.items[0].itemId").value(testItem.getId()))
                .andExpect(jsonPath("$.items[0].quantity").value(3));
    }

    @Test
    void shouldUpdateItemQuantity() throws Exception {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(Status.PENDING);
        order.setTotalPrice(BigDecimal.valueOf(199.98));
        order.setDeleted(false);
        Order savedOrder = orderRepository.save(order);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(savedOrder);
        orderItem.setItem(testItem);
        orderItem.setQuantity(2L);
        orderItemRepository.save(orderItem);

        mockMvc.perform(put("/api/v1/orders/{orderId}/items/{itemId}", savedOrder.getId(), testItem.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .param("quantity", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPrice").value(499.95))
                .andExpect(jsonPath("$.items[0].quantity").value(5));
    }

    @Test
    void shouldRemoveItemFromOrder() throws Exception {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(Status.PENDING);
        order.setTotalPrice(BigDecimal.valueOf(199.98));
        order.setDeleted(false);
        Order savedOrder = orderRepository.save(order);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(savedOrder);
        orderItem.setItem(testItem);
        orderItem.setQuantity(2L);
        orderItemRepository.save(orderItem);

        mockMvc.perform(delete("/api/v1/orders/{orderId}/items/{itemId}", savedOrder.getId(), testItem.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPrice").value(0));
    }

    @Test
    void shouldDeleteOrder() throws Exception {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(Status.PENDING);
        order.setTotalPrice(BigDecimal.valueOf(99.99));
        order.setDeleted(false);
        Order savedOrder = orderRepository.save(order);

        mockMvc.perform(delete("/api/v1/orders/{id}", savedOrder.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/orders/{id}", savedOrder.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnAllOrdersAsAdmin() throws Exception {
        Order order1 = new Order();
        order1.setUserId(1L);
        order1.setStatus(Status.PENDING);
        order1.setTotalPrice(BigDecimal.valueOf(100));
        order1.setDeleted(false);
        orderRepository.save(order1);

        Order order2 = new Order();
        order2.setUserId(2L);
        order2.setStatus(Status.CONFIRMED);
        order2.setTotalPrice(BigDecimal.valueOf(200));
        order2.setDeleted(false);
        orderRepository.save(order2);

        mockMvc.perform(get("/api/v1/orders/admin/all")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    void shouldFilterOrdersByStatusAndDate() throws Exception {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(Status.CONFIRMED);
        order.setTotalPrice(BigDecimal.valueOf(100));
        order.setDeleted(false);
        orderRepository.save(order);

        mockMvc.perform(get("/api/v1/orders/admin/all")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].status").value("CONFIRMED"));
    }
}