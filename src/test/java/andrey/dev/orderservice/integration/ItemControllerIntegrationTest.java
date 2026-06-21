package andrey.dev.orderservice.integration;

import andrey.dev.orderservice.entity.Item;
import andrey.dev.orderservice.entity.dto.ItemRequest;
import andrey.dev.orderservice.repository.ItemRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
public class ItemControllerIntegrationTest {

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
    private ItemRepository itemRepository;

    private String adminToken;
    private String userToken;
    private Long adminId = 1L;
    private Long userId = 2L;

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
        itemRepository.deleteAll();

        adminToken = generateJwtToken(adminId, "ADMIN");
        userToken = generateJwtToken(userId, "USER");
    }

    @Test
    void shouldCreateItemAsAdmin() throws Exception {
        ItemRequest request = new ItemRequest();
        request.setName("New Item");
        request.setPrice(BigDecimal.valueOf(49.99));

        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("New Item"))
                .andExpect(jsonPath("$.price").value(49.99));
    }

    @Test
    void shouldNotCreateItemAsUser() throws Exception {
        ItemRequest request = new ItemRequest();
        request.setName("New Item");
        request.setPrice(BigDecimal.valueOf(49.99));

        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldGetItemById() throws Exception {
        Item item = new Item();
        item.setName("Test Item");
        item.setPrice(BigDecimal.valueOf(99.99));
        Item savedItem = itemRepository.save(item);

        mockMvc.perform(get("/api/v1/items/{id}", savedItem.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedItem.getId()))
                .andExpect(jsonPath("$.name").value("Test Item"))
                .andExpect(jsonPath("$.price").value(99.99));
    }

    @Test
    void shouldReturn404WhenItemNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/items/{id}", 9999L)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetAllItemsWithPagination() throws Exception {
        for (int i = 0; i < 15; i++) {
            Item item = new Item();
            item.setName("Item " + i);
            item.setPrice(BigDecimal.valueOf(10 + i));
            itemRepository.save(item);
        }

        mockMvc.perform(get("/api/v1/items")
                        .header("Authorization", "Bearer " + userToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.totalElements").value(15));
    }

    @Test
    void shouldUpdateItemAsAdmin() throws Exception {
        Item item = new Item();
        item.setName("Old Name");
        item.setPrice(BigDecimal.valueOf(50));
        Item savedItem = itemRepository.save(item);

        ItemRequest request = new ItemRequest();
        request.setName("Updated Name");
        request.setPrice(BigDecimal.valueOf(75));

        mockMvc.perform(put("/api/v1/items/{id}", savedItem.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.price").value(75));
    }

    @Test
    void shouldNotUpdateItemAsUser() throws Exception {
        Item item = new Item();
        item.setName("Old Name");
        item.setPrice(BigDecimal.valueOf(50));
        Item savedItem = itemRepository.save(item);

        ItemRequest request = new ItemRequest();
        request.setName("Updated Name");
        request.setPrice(BigDecimal.valueOf(75));

        mockMvc.perform(put("/api/v1/items/{id}", savedItem.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldUpdateItemPrice() throws Exception {
        Item item = new Item();
        item.setName("Test Item");
        item.setPrice(BigDecimal.valueOf(100));
        Item savedItem = itemRepository.save(item);

        mockMvc.perform(patch("/api/v1/items/{id}/price", savedItem.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .param("price", "150"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(150));
    }

    @Test
    void shouldDeleteItemAsAdmin() throws Exception {
        Item item = new Item();
        item.setName("To Delete");
        item.setPrice(BigDecimal.valueOf(50));
        Item savedItem = itemRepository.save(item);

        mockMvc.perform(delete("/api/v1/items/{id}", savedItem.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/items/{id}", savedItem.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldNotDeleteItemAsUser() throws Exception {
        Item item = new Item();
        item.setName("To Delete");
        item.setPrice(BigDecimal.valueOf(50));
        Item savedItem = itemRepository.save(item);

        mockMvc.perform(delete("/api/v1/items/{id}", savedItem.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldCreateItemWithTimestamps() throws Exception {
        ItemRequest request = new ItemRequest();
        request.setName("Timestamp Item");
        request.setPrice(BigDecimal.valueOf(99.99));

        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());
    }
}