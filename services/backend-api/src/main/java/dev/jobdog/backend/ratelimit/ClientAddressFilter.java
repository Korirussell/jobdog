package dev.jobdog.backend.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ClientAddressFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String forwardedFor = String.join(",", Collections.list(request.getHeaders("X-Forwarded-For")));
        request.setAttribute(ClientAddress.ATTRIBUTE,
                ClientAddress.resolve(request.getRemoteAddr(), forwardedFor.isBlank() ? null : forwardedFor));
        filterChain.doFilter(request, response);
    }
}
