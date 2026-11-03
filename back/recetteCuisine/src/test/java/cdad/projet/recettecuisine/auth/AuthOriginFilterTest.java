package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.config.AuthOriginFilter;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class AuthOriginFilterTest {
    static Stream<Arguments> origins() {
        return Stream.of(
                Arguments.of("http://localhost", null, "application/json", true),
                Arguments.of(null, null, "application/json", true),
                Arguments.of("http://localhost", "same-origin", "application/json;charset=UTF-8", true),
                Arguments.of("http://localhost:8081", null, "application/json", false),
                Arguments.of("https://localhost", null, "application/json", false),
                Arguments.of("http://localhost.evil.example", null, "application/json", false),
                Arguments.of("null", null, "application/json", false),
                Arguments.of("http://localhost/path", null, "application/json", false),
                Arguments.of(null, "cross-site", "application/json", false),
                Arguments.of(null, null, "application/x-www-form-urlencoded", false),
                Arguments.of(null, null, "multipart/form-data", false),
                Arguments.of(null, null, null, false));
    }

    @ParameterizedTest
    @MethodSource("origins")
    void requiresJsonAndRejectsCrossOriginIncludingNullOrigin(String origin, String site, String contentType, boolean allowed) throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/refresh/");
        request.setServletPath("/api/v1/auth/refresh/");
        request.setContentType(contentType);
        if (origin != null) request.addHeader("Origin", origin);
        if (site != null) request.addHeader("Sec-Fetch-Site", site);
        var response = new MockHttpServletResponse();
        var invoked = new AtomicBoolean();
        new AuthOriginFilter().doFilter(request, response, (req, res) -> invoked.set(true));
        assertEquals(allowed, invoked.get());
        assertEquals(allowed ? 200 : 403, response.getStatus());
    }
}
