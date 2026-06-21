package andrey.dev.orderservice.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class FeignAuthInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.getCredentials() instanceof String) {
            String token = (String) auth.getCredentials();
            log.debug("Adding Authorization header to request: {}", template.url());
            template.header("Authorization", "Bearer " + token);
        } else {
            log.warn("No token found in SecurityContext for request: {}", template.url());
        }
    }
}
