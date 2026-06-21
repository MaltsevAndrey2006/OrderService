package andrey.dev.orderservice.service;

import andrey.dev.orderservice.client.UserServiceClient;
import andrey.dev.orderservice.entity.dto.UserResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserClientService {

    private final UserServiceClient userServiceClient;

    @CircuitBreaker(name = "userService", fallbackMethod = "getUserFallback")
    public UserResponse getUserById(Long userId) {
        log.info("Calling user-service to get user info for id: {}", userId);
        return userServiceClient.getUserById(userId);
    }

    private UserResponse getUserFallback(Long userId, Exception ex) {
        log.warn("User service unavailable for id: {}. Returning fallback. Error: {}", userId, ex.getMessage());

        UserResponse fallbackUser = new UserResponse();
        fallbackUser.setId(userId);
        fallbackUser.setName("Unknown");
        fallbackUser.setSurname("User");
        fallbackUser.setEmail("unknown@gmail.com");
        fallbackUser.setActive(false);
        return fallbackUser;
    }
}
