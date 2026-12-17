package com.bookworm;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

class OpenApiSpecTest {

    @SuppressWarnings("unchecked")
    private Map<String, Object> load() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/static/openapi.yaml")) {
            assertThat(in).as("openapi.yaml on classpath").isNotNull();
            return new Yaml().load(in);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void specParsesAndDeclaresRequiredOperations() throws Exception {
        Map<String, Object> spec = load();
        assertThat(spec.get("openapi")).isEqualTo("3.0.3");
        Map<String, Object> paths = (Map<String, Object>) spec.get("paths");
        assertThat(paths.keySet()).contains(
                "/auth/register", "/auth/login", "/users/me", "/users/me/addresses", "/users/me/addresses/{id}",
                "/users/me/gift-points", "/categories", "/books", "/books/{id}", "/books/{id}/related",
                "/books/{id}/stock", "/books/{id}/reviews", "/books/sections/bestsellers",
                "/books/sections/new-launches", "/authors", "/authors/{id}", "/publishers",
                "/publishers/{id}/books", "/wishlist", "/wishlist/{bookId}", "/cart", "/cart/items",
                "/cart/items/{bookId}", "/cart/coupon", "/orders", "/orders/{id}", "/orders/{id}/cancel",
                "/orders/{id}/buy-again", "/orders/{orderId}/payments", "/orders/{id}/shipment",
                "/recommendations", "/actuator/health");
    }

    @Test
    @SuppressWarnings("unchecked")
    void allRefsResolveAndPaymentModelsHaveNoStoredCvv() throws Exception {
        String raw = Files.readString(Path.of("src/main/resources/static/openapi.yaml"));
        Map<String, Object> components = (Map<String, Object>) load().get("components");
        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
        Map<String, Object> responses = (Map<String, Object>) components.get("responses");

        var m = java.util.regex.Pattern.compile("\\$ref: '#/components/(schemas|responses)/([A-Za-z]+)'").matcher(raw);
        while (m.find()) {
            Map<String, Object> target = m.group(1).equals("schemas") ? schemas : responses;
            assertThat(target).as("ref " + m.group(0)).containsKey(m.group(2));
        }
        // CVV must be write-only on the request and absent from every response model.
        Map<String, Object> dto = (Map<String, Object>) ((Map<String, Object>) schemas.get("PaymentDto")).get("properties");
        assertThat(dto).doesNotContainKey("cvv").doesNotContainKey("cardNumber");
    }
}
