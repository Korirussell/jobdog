package dev.jobdog.backend.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;

@Component
public class RateLimiter {

    private static final int MAX_TRACKED_KEYS = 50_000;

    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .maximumSize(MAX_TRACKED_KEYS)
            .expireAfterAccess(Duration.ofHours(25))
            .build();

    public void require(RateLimit limit, Object key) {
        String bucketKey = limit.name() + ":" + key.toString().trim().toLowerCase(Locale.ROOT);
        Bucket bucket = buckets.get(bucketKey, ignored -> newBucket(limit));
        if (!bucket.tryConsume(1)) {
            throw new TooManyRequestsException(limit.message());
        }
    }

    private static Bucket newBucket(RateLimit limit) {
        Refill refill = Refill.intervally(limit.capacity(), limit.window());
        return Bucket.builder().addLimit(Bandwidth.classic(limit.capacity(), refill)).build();
    }
}
