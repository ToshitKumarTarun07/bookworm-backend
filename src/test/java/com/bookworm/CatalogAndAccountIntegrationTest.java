package com.bookworm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.bookworm.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Admin catalogue CRUD, profile/address management and cart quantity rules. */
class CatalogAndAccountIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private ResultActions call(MockHttpServletRequestBuilder b, String token, String body) throws Exception {
        if (token != null) b.header("Authorization", "Bearer " + token);
        if (body != null) b.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(b);
    }

    private JsonNode read(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private String register() throws Exception {
        String email = "c" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        call(MockMvcRequestBuilders.post("/api/v1/auth/register"), null, """
                {"email":"%s","password":"S3cur3Pass!","firstName":"T","lastName":"U"}""".formatted(email))
                .andExpect(status().isCreated());
        return read(call(MockMvcRequestBuilders.post("/api/v1/auth/login"), null, """
                {"email":"%s","password":"S3cur3Pass!"}""".formatted(email))).get("accessToken").asText();
    }

    private long joyId() throws Exception {
        return read(mvc.perform(MockMvcRequestBuilders.get("/api/v1/books").param("q", "Joy of Minimalism")))
                .get("content").get(0).get("id").asLong();
    }

    private long address(String token) throws Exception {
        return read(call(MockMvcRequestBuilders.post("/api/v1/users/me/addresses"), token, """
                {"firstName":"T","lastName":"U","line1":"1 MG Road","city":"Bengaluru","state":"KA",
                 "pinCode":"560001","phone":"+919876543210"}""").andExpect(status().isCreated())).get("id").asLong();
    }

    @Test
    void adminBookCrudAndDuplicateIsbn() throws Exception {
        String admin = read(call(MockMvcRequestBuilders.post("/api/v1/auth/login"), null,
                "{\"email\":\"admin@bookworm.com\",\"password\":\"Admin@123\"}")).get("accessToken").asText();
        String isbn = "978" + System.nanoTime() % 10_000_000_000L;
        String req = """
                {"isbn":"%s","title":"Admin Made","description":"d","format":"EBOOK","price":99,"stock":5,
                 "publishedDate":"2025-01-01","deliveryDays":1,"categoryId":1,"authorId":1,"publisherId":1,
                 "tags":["Fiction","BrandNewTag"]}""".formatted(isbn);

        long id = read(call(MockMvcRequestBuilders.post("/api/v1/books"), admin, req)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tags", Matchers.hasItem("BrandNewTag")))).get("id").asLong();
        call(MockMvcRequestBuilders.post("/api/v1/books"), admin, req)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_ISBN"));
        call(MockMvcRequestBuilders.put("/api/v1/books/" + id), admin, req.replace("Admin Made", "Admin Edited"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Admin Edited"));
        call(MockMvcRequestBuilders.delete("/api/v1/books/" + id), admin, null).andExpect(status().isNoContent());
        call(MockMvcRequestBuilders.get("/api/v1/books/" + id), null, null).andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.delete("/api/v1/books/" + id), admin, null).andExpect(status().isNotFound());
    }

    @Test
    void adminCannotReferenceMissingCategory() throws Exception {
        String admin = read(call(MockMvcRequestBuilders.post("/api/v1/auth/login"), null,
                "{\"email\":\"admin@bookworm.com\",\"password\":\"Admin@123\"}")).get("accessToken").asText();
        String req = """
                {"isbn":"978%d","title":"X","format":"EBOOK","price":9,"stock":1,"publishedDate":"2025-01-01",
                 "categoryId":99999,"authorId":1,"publisherId":1}""".formatted(System.nanoTime() % 10_000_000_000L);
        call(MockMvcRequestBuilders.post("/api/v1/books"), admin, req)
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void healthAndSpecArePublic() throws Exception {
        call(MockMvcRequestBuilders.get("/actuator/health"), null, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        call(MockMvcRequestBuilders.get("/openapi.yaml"), null, null).andExpect(status().isOk());
        call(MockMvcRequestBuilders.get("/swagger-ui.html"), null, null).andExpect(status().is3xxRedirection());
        call(MockMvcRequestBuilders.get("/swagger-ui/index.html"), null, null).andExpect(status().isOk());
    }

    @Test
    void authorsAndPublishers() throws Exception {
        call(MockMvcRequestBuilders.get("/api/v1/authors"), null, null).andExpect(jsonPath("$.length()").value(10));
        call(MockMvcRequestBuilders.get("/api/v1/authors/7"), null, null)
                .andExpect(jsonPath("$.name").value("Daniel Reed")).andExpect(jsonPath("$.books.length()").value(2));
        call(MockMvcRequestBuilders.get("/api/v1/authors/9999"), null, null).andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.get("/api/v1/publishers"), null, null).andExpect(jsonPath("$.length()").value(4));
        call(MockMvcRequestBuilders.get("/api/v1/publishers/1/books"), null, null).andExpect(status().isOk());
        call(MockMvcRequestBuilders.get("/api/v1/publishers/9999/books"), null, null).andExpect(status().isNotFound());
    }

    @Test
    void profileUpdate() throws Exception {
        String token = register();
        call(MockMvcRequestBuilders.put("/api/v1/users/me"), token,
                "{\"firstName\":\"New\",\"lastName\":\"Name\",\"phone\":\"+911234567890\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("New"));
        call(MockMvcRequestBuilders.get("/api/v1/users/me"), token, null)
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void addressDefaultsUpdateValidationAndOwnership() throws Exception {
        String token = register();
        long first = address(token);
        long second = read(call(MockMvcRequestBuilders.post("/api/v1/users/me/addresses"), token, """
                {"firstName":"A","lastName":"B","line1":"2 Park St","city":"Pune","state":"MH",
                 "pinCode":"411001","phone":"+919999999999","isDefault":true}""")
                .andExpect(status().isCreated())).get("id").asLong();

        JsonNode list = read(call(MockMvcRequestBuilders.get("/api/v1/users/me/addresses"), token, null));
        assertThat(list).hasSize(2);
        for (JsonNode a : list) {
            assertThat(a.get("isDefault").asBoolean()).isEqualTo(a.get("id").asLong() == second);
        }
        call(MockMvcRequestBuilders.put("/api/v1/users/me/addresses/" + first), token, """
                {"firstName":"Z","lastName":"Y","line1":"9 Lane","city":"Delhi","state":"DL",
                 "pinCode":"110001","phone":"+918888888888","isDefault":true}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.isDefault").value(true));
        call(MockMvcRequestBuilders.post("/api/v1/users/me/addresses"), token,
                "{\"firstName\":\"A\",\"pinCode\":\"12\"}").andExpect(status().isBadRequest());

        String other = register();
        call(MockMvcRequestBuilders.delete("/api/v1/users/me/addresses/" + first), other, null)
                .andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.delete("/api/v1/users/me/addresses/" + first), token, null)
                .andExpect(status().isNoContent());
    }

    @Test
    void duplicateRegistrationIsRejected() throws Exception {
        call(MockMvcRequestBuilders.post("/api/v1/auth/register"), null, """
                {"email":"DEMO@bookworm.com","password":"S3cur3Pass!","firstName":"D","lastName":"D"}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));
    }

    @Test
    void cartQuantityRulesAndEmptyCartCheckout() throws Exception {
        String token = register();
        long book = joyId();
        call(MockMvcRequestBuilders.post("/api/v1/cart/items"), token, "{\"bookId\":" + book + ",\"quantity\":2}")
                .andExpect(status().isCreated());
        call(MockMvcRequestBuilders.patch("/api/v1/cart/items/" + book), token, "{\"quantity\":3}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.itemCount").value(3));
        call(MockMvcRequestBuilders.patch("/api/v1/cart/items/" + book), token, "{\"quantity\":11}")
                .andExpect(status().isBadRequest());
        call(MockMvcRequestBuilders.patch("/api/v1/cart/items/" + book), token, "{\"quantity\":0}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        call(MockMvcRequestBuilders.delete("/api/v1/cart/items/" + book), token, null)
                .andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.patch("/api/v1/cart/items/" + book), token, "{\"quantity\":2}")
                .andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.post("/api/v1/orders"), token, "{\"addressId\":" + address(token) + "}")
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("CART_EMPTY"));
    }

    @Test
    void couponIsDroppedWhenCartFallsBelowMinimum() throws Exception {
        String token = register();
        long book = joyId(); // 149 each
        call(MockMvcRequestBuilders.post("/api/v1/cart/items"), token, "{\"bookId\":" + book + ",\"quantity\":2}")
                .andExpect(status().isCreated());
        call(MockMvcRequestBuilders.post("/api/v1/cart/coupon"), token, "{\"code\":\"welcome10\"}") // 298 >= 200
                .andExpect(status().isOk()).andExpect(jsonPath("$.couponCode").value("WELCOME10"));
        call(MockMvcRequestBuilders.patch("/api/v1/cart/items/" + book), token, "{\"quantity\":1}") // 149 < 200
                .andExpect(status().isOk()).andExpect(jsonPath("$.couponCode").doesNotExist());
        call(MockMvcRequestBuilders.delete("/api/v1/cart/coupon"), token, null).andExpect(status().isOk());
    }

    @Test
    void cannotAddMoreThanStock() throws Exception {
        String token = register();
        call(MockMvcRequestBuilders.post("/api/v1/cart/items"), token, "{\"bookId\":999999}")
                .andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.post("/api/v1/cart/items"), token, "{\"bookId\":" + joyId() + ",\"quantity\":11}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void reviewsListIsPaginatedAndMissingBookIs404() throws Exception {
        String token = register();
        long book = joyId();
        call(MockMvcRequestBuilders.post("/api/v1/books/" + book + "/reviews"), token,
                "{\"rating\":5,\"comment\":\"Lovely\"}").andExpect(status().isCreated());
        call(MockMvcRequestBuilders.get("/api/v1/books/" + book + "/reviews"), null, null)
                .andExpect(jsonPath("$.content[0].comment").value("Lovely"))
                .andExpect(jsonPath("$.totalElements").value(Matchers.greaterThanOrEqualTo(1)));
        call(MockMvcRequestBuilders.get("/api/v1/books/999999/reviews"), null, null).andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.post("/api/v1/books/999999/reviews"), token, "{\"rating\":3}")
                .andExpect(status().isNotFound());
        call(MockMvcRequestBuilders.post("/api/v1/wishlist/999999"), token, null).andExpect(status().isNotFound());
    }
}
