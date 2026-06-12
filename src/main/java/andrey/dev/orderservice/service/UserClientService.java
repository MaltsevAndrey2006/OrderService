package andrey.dev.orderservice.service;

import andrey.dev.orderservice.client.UserServiceClient;
import andrey.dev.orderservice.entity.dto.UserResponse;
import andrey.dev.orderservice.exception.exceptions.ExternalServiceException;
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
        log.error("User service fallback triggered for userId: {}. Cause: {}",
                userId, ex.getMessage(), ex);

        throw new ExternalServiceException(
                String.format("User service is unavailable. Could not fetch user with ID: %d", userId),
                ex
        );
    }
}
