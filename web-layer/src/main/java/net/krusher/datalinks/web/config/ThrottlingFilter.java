package net.krusher.datalinks.web.config;

import jakarta.ws.rs.core.UriInfo;
import java.util.Set;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.RoutingContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;

@Provider
public class ThrottlingFilter implements ContainerRequestFilter {

    private static final Set<String> CREDENTIAL_PATHS = Set.of("user/login", "user/signup", "user/requestReset");

    private final Cache<String, Bucket> buckets;

    @ConfigProperty(name = "app.throttling.authCapacity", defaultValue = "10")
    int authCapacity;

    @ConfigProperty(name = "app.throttling.capacity", defaultValue = "120")
    int capacity;

    @ConfigProperty(name = "app.throttling.refillTokens", defaultValue = "80")
    int refillTokens;

    @ConfigProperty(name = "app.throttling.refillMinutes", defaultValue = "1")
    int refillMinutes;

    @ConfigProperty(name = "app.throttling.maxSize", defaultValue = "10000")
    int maxSize;

    @ConfigProperty(name = "app.throttling.expireMinutes", defaultValue = "60")
    int expireMinutes;

    @Inject
    RoutingContext routingContext;

    public ThrottlingFilter() {
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(60))
                .maximumSize(10000)
                .build();
    }

    private Bucket createNewBucket(int size, int refill) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(size)
                .refillGreedy(refill, Duration.ofMinutes(refillMinutes))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String clientIp = Optional.ofNullable(routingContext)
                .map(rc -> rc.request().remoteAddress())
                .map(SocketAddress::host)
                .orElse("unknown");
        String path = Optional.ofNullable(requestContext.getUriInfo())
                .map(UriInfo::getPath)
                .map(value -> value.startsWith("/") ? value.substring(1) : value)
                .orElse("");

        Bucket bucket;
        if (CREDENTIAL_PATHS.contains(path)) {
            bucket = buckets.get(clientIp + "|auth", k -> createNewBucket(authCapacity, authCapacity));
        } else if (path.startsWith("file/get/")) {
            // Image heavy pages make many of these at once, so they get their own, larger, allowance.
            bucket = buckets.get(clientIp + "|file", k -> createNewBucket(capacity * 5, refillTokens * 5));
        } else {
            bucket = buckets.get(clientIp, k -> createNewBucket(capacity, refillTokens));
        }

        if (!bucket.tryConsume(1)) {
            requestContext.abortWith(Response.status(Response.Status.TOO_MANY_REQUESTS)
                    .header("Retry-After", "60")
                    .entity("Too many requests")
                    .build());
        }
    }
}
