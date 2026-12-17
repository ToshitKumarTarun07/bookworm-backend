package com.bookworm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.bookworm.order.service.PendingOrderReleaseJob;
import com.bookworm.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class CustomerJourneyIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired PendingOrderReleaseJob releaseJob;

    // ---------- helpers ----------
    private JsonNode body(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private ResultActions post(String url, String token, String payload) throws Exception {
        var b = MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON)
                .content(payload == null ? "{}" : payload);
        if (token != null) b.header("Authorization", "Bearer " + token);
        return mvc.perform(b);
    }

    private ResultActions get(String url, String token) throws Exception {
        var b = MockMvcRequestBuilders.get(url);
        if (token != null) b.header("Authorization", "Bearer " + token);
        return mvc.perform(b);
    }

    private String registerAndLogin() throws Exception {
        String email = "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        post("/api/v1/auth/register", null, """
                {"email":"%s","password":"S3cur3Pass!","firstName":"Test","lastName":"User"}""".formatted(email))
                .andExpect(status().isCreated());
        return body(post("/api/v1/auth/login", null, """
                {"email":"%s","password":"S3cur3Pass!"}""".formatted(email))
                .andExpect(status().isOk())).get("accessToken").asText();
    }

    private long bookId(String title) throws Exception {
        JsonNode page = body(mvc.perform(MockMvcRequestBuilders.get("/api/v1/books").param("q", title))
                .andExpect(status().isOk()));
        return page.get("content").get(0).get("id").asLong();
    }

    private long addAddress(String token) throws Exception {
        return body(post("/api/v1/users/me/addresses", token, """
                {"firstName":"Test","lastName":"User","line1":"1 MG Road","city":"Bengaluru","state":"Karnataka",
                 "pinCode":"560001","country":"India","phone":"+919876543210","isDefault":true}""")
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private void addToCart(String token, long bookId, int qty) throws Exception {
        post("/api/v1/cart/items", token, "{\"bookId\":%d,\"quantity\":%d}".formatted(bookId, qty))
                .andExpect(status().isCreated());
    }

    private long placeOrder(String token, long addressId, int points) throws Exception {
        return body(post("/api/v1/orders", token, "{\"addressId\":%d,\"giftPointsToRedeem\":%d}"
                .formatted(addressId, points)).andExpect(status().isCreated())).get("id").asLong();
    }

    private static final String UPI = "{\"method\":\"UPI\",\"upiId\":\"reader@okbank\"}";

    // ---------- the full journey ----------
    @Test
    void fullCustomerJourney() throws Exception {
        String token = registerAndLogin();

        // search
        long joy = bookId("Joy of Minimalism");
        long path = bookId("The Path to Success");
        get("/api/v1/books/" + joy, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.author.name").value("Daniel Reed"))
                .andExpect(jsonPath("$.price").value(149.0))
                .andExpect(jsonPath("$.estimatedDeliveryDate").exists());

        // cart + coupon (cart wireframe: 149 + 359 = 508)
        addToCart(token, joy, 1);
        addToCart(token, path, 1);
        JsonNode cart = body(post("/api/v1/cart/coupon", token, "{\"code\":\"WELCOME10\"}").andExpect(status().isOk()));
        assertThat(cart.get("subtotal").decimalValue()).isEqualByComparingTo("508");
        assertThat(cart.get("discount").decimalValue()).isEqualByComparingTo("50.80");
        assertThat(cart.get("deliveryCharge").decimalValue()).isEqualByComparingTo("0");
        assertThat(cart.get("total").decimalValue()).isEqualByComparingTo("512.06"); // 508-50.80+54.86(tax on 457.20)

        // place order -> PENDING_PAYMENT, cart cleared, stock decremented
        int stockBefore = jdbc.queryForObject("select stock from books where id=?", Integer.class, joy);
        long address = addAddress(token);
        JsonNode order = body(post("/api/v1/orders", token, "{\"addressId\":%d}".formatted(address))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING_PAYMENT")));
        long orderId = order.get("id").asLong();
        assertThat(jdbc.queryForObject("select stock from books where id=?", Integer.class, joy))
                .isEqualTo(stockBefore - 1);
        get("/api/v1/cart", token).andExpect(jsonPath("$.items").isEmpty());

        // pay by UPI -> CONFIRMED, shipment created, copiesSold incremented, card data absent
        int soldBefore = jdbc.queryForObject("select copies_sold from books where id=?", Integer.class, joy);
        ResultActions paid = post("/api/v1/orders/" + orderId + "/payments", token, UPI)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.payment.maskedInstrument").value("reader@okbank"))
                .andExpect(jsonPath("$.shipment.carrier").exists())
                .andExpect(jsonPath("$.order.items.length()").value(2));
        assertThat(paid.andReturn().getResponse().getContentAsString()).doesNotContain("cvv");
        assertThat(jdbc.queryForObject("select copies_sold from books where id=?", Integer.class, joy))
                .isEqualTo(soldBefore + 1);

        // confirmation + history
        get("/api/v1/orders/" + orderId, token).andExpect(jsonPath("$.status").value("CONFIRMED"));
        get("/api/v1/orders", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(orderId))
                .andExpect(jsonPath("$.content[0].items.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(1));
        get("/api/v1/orders/" + orderId + "/shipment", token).andExpect(status().isOk());

        // gift points earned: floor(512.06/100)=5
        get("/api/v1/users/me/gift-points", token).andExpect(jsonPath("$.balance").value(5));

        // buy again
        post("/api/v1/orders/" + orderId + "/buy-again", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.cart.items.length()").value(2))
                .andExpect(jsonPath("$.unavailable").isEmpty());

        // recommendations for a buyer exclude what they bought
        JsonNode recs = body(get("/api/v1/recommendations", token).andExpect(status().isOk()));
        for (JsonNode r : recs) assertThat(r.get("id").asLong()).isNotIn(joy, path);

        // cancel within 48h -> stock restored, payment refunded, points reversed
        post("/api/v1/orders/" + orderId + "/cancel", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(jdbc.queryForObject("select stock from books where id=?", Integer.class, joy))
                .isEqualTo(stockBefore);
        assertThat(jdbc.queryForObject("select copies_sold from books where id=?", Integer.class, joy))
                .isEqualTo(soldBefore);
        assertThat(jdbc.queryForObject("select status from payments where order_id=?", String.class, orderId))
                .isEqualTo("REFUNDED");
        get("/api/v1/users/me/gift-points", token).andExpect(jsonPath("$.balance").value(0));
    }

    // ---------- negative cases ----------
    @Test
    void outOfStockReturns409ListingItems() throws Exception {
        String token = registerAndLogin();
        long book = bookId("The Lost Kitten");
        addToCart(token, book, 2);
        long address = addAddress(token);
        jdbc.update("update books set stock=1 where id=?", book);
        try {
            post("/api/v1/orders", token, "{\"addressId\":%d}".formatted(address))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("OUT_OF_STOCK"))
                    .andExpect(jsonPath("$.details[0].bookId").value(book))
                    .andExpect(jsonPath("$.details[0].available").value(1));
            assertThat(jdbc.queryForObject("select stock from books where id=?", Integer.class, book)).isEqualTo(1);
        } finally {
            jdbc.update("update books set stock=20 where id=?", book);
        }
    }

    @Test
    void invalidCouponAndMinimumOrder() throws Exception {
        String token = registerAndLogin();
        addToCart(token, bookId("The Vanishing House"), 1); // 99
        post("/api/v1/cart/coupon", token, "{\"code\":\"NOPE\"}")
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("COUPON_INVALID"));
        post("/api/v1/cart/coupon", token, "{\"code\":\"WELCOME10\"}")
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("MIN_ORDER_NOT_MET"));
    }

    @Test
    void cancellationAfter48HoursIsRejected() throws Exception {
        String token = registerAndLogin();
        addToCart(token, bookId("Joy of Minimalism"), 1);
        long orderId = placeOrder(token, addAddress(token), 0);
        post("/api/v1/orders/" + orderId + "/payments", token, UPI).andExpect(status().isOk());
        jdbc.update("update orders set placed_at = placed_at - interval '49 hours' where id=?", orderId);
        post("/api/v1/orders/" + orderId + "/cancel", token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANCELLATION_WINDOW_EXPIRED"));
    }

    @Test
    void shippedOrderCannotBeCancelled() throws Exception {
        String token = registerAndLogin();
        addToCart(token, bookId("Joy of Minimalism"), 1);
        long orderId = placeOrder(token, addAddress(token), 0);
        post("/api/v1/orders/" + orderId + "/payments", token, UPI).andExpect(status().isOk());
        jdbc.update("update orders set status='SHIPPED' where id=?", orderId);
        post("/api/v1/orders/" + orderId + "/cancel", token, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_CANCELLABLE"));
    }

    @Test
    void invalidCardIsRejectedAndOrderStaysPending() throws Exception {
        String token = registerAndLogin();
        addToCart(token, bookId("Joy of Minimalism"), 1);
        long orderId = placeOrder(token, addAddress(token), 0);
        post("/api/v1/orders/" + orderId + "/payments", token, """
                {"method":"CREDIT_CARD","cardNumber":"4242424242424241","nameOnCard":"T U","expiry":"12/35","cvv":"123"}""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT_DETAILS"));
        get("/api/v1/orders/" + orderId, token).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    void declinedPaymentKeepsOrderPendingAndStoresOnlyMaskedCard() throws Exception {
        String token = registerAndLogin();
        addToCart(token, bookId("Joy of Minimalism"), 1);
        long orderId = placeOrder(token, addAddress(token), 0);
        // valid Luhn card ending 0002 -> mock gateway declines
        post("/api/v1/orders/" + orderId + "/payments", token, """
                {"method":"CREDIT_CARD","cardNumber":"4000000000000002","nameOnCard":"T U","expiry":"12/35","cvv":"123"}""")
                .andExpect(status().isPaymentRequired()).andExpect(jsonPath("$.code").value("PAYMENT_FAILED"));
        get("/api/v1/orders/" + orderId, token).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
        assertThat(jdbc.queryForObject("select masked_instrument from payments where order_id=?", String.class, orderId))
                .isEqualTo("**** 0002");
        // retry succeeds
        post("/api/v1/orders/" + orderId + "/payments", token, UPI).andExpect(status().isOk());
    }

    @Test
    void paymentIsIdempotentWithSameKey() throws Exception {
        String token = registerAndLogin();
        addToCart(token, bookId("Joy of Minimalism"), 1);
        long orderId = placeOrder(token, addAddress(token), 0);
        for (int i = 0; i < 2; i++) {
            mvc.perform(MockMvcRequestBuilders.post("/api/v1/orders/" + orderId + "/payments")
                            .header("Authorization", "Bearer " + token).header("Idempotency-Key", "k-1")
                            .contentType(MediaType.APPLICATION_JSON).content(UPI))
                    .andExpect(status().isOk());
        }
        assertThat(jdbc.queryForObject("select count(*) from payments where order_id=?", Integer.class, orderId))
                .isEqualTo(1);
    }

    @Test
    void anotherUsersOrderIsNotAccessible() throws Exception {
        String owner = registerAndLogin();
        String other = registerAndLogin();
        addToCart(owner, bookId("Joy of Minimalism"), 1);
        long orderId = placeOrder(owner, addAddress(owner), 0);
        get("/api/v1/orders/" + orderId, other).andExpect(status().isNotFound());
        post("/api/v1/orders/" + orderId + "/cancel", other, null).andExpect(status().isNotFound());
        post("/api/v1/orders/" + orderId + "/payments", other, UPI).andExpect(status().isNotFound());
    }

    @Test
    void reviewRules() throws Exception {
        String token = registerAndLogin();
        long book = bookId("The Art of Focus");
        String tooLong = "x".repeat(101);
        post("/api/v1/books/" + book + "/reviews", token, "{\"rating\":5,\"comment\":\"%s\"}".formatted(tooLong))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        post("/api/v1/books/" + book + "/reviews", token, "{\"rating\":6}").andExpect(status().isBadRequest());
        post("/api/v1/books/" + book + "/reviews", token, "{\"rating\":4,\"comment\":\"Good\"}")
                .andExpect(status().isCreated());
        post("/api/v1/books/" + book + "/reviews", token, "{\"rating\":5}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_REVIEW"));
        get("/api/v1/books/" + book, null).andExpect(jsonPath("$.avgRating").value(4.0));
    }

    @Test
    void giftPointsRules() throws Exception {
        String token = registerAndLogin(); // new user: balance 0
        addToCart(token, bookId("Joy of Minimalism"), 1);
        long address = addAddress(token);
        post("/api/v1/orders", token, "{\"addressId\":%d,\"giftPointsToRedeem\":10}".formatted(address))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_GIFT_POINTS"));
    }

    @Test
    void demoUserCanRedeemUpTo20PercentAndPointsAreRestoredOnCancel() throws Exception {
        String token = body(post("/api/v1/auth/login", null,
                "{\"email\":\"demo@bookworm.com\",\"password\":\"Demo@1234\"}").andExpect(status().isOk()))
                .get("accessToken").asText();
        int balance = body(get("/api/v1/users/me/gift-points", token)).get("balance").asInt();
        assertThat(balance).isGreaterThanOrEqualTo(200);
        long book = bookId("Spice & Soul"); // 649
        addToCart(token, book, 1);
        long address = body(get("/api/v1/users/me/addresses", token)).get(0).get("id").asLong();
        // total before points = 649*1.12 = 726.88 -> 20% = 145 max
        post("/api/v1/orders", token, "{\"addressId\":%d,\"giftPointsToRedeem\":146}".formatted(address))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("GIFT_POINTS_LIMIT_EXCEEDED"));
        long orderId = placeOrder(token, address, 100);
        get("/api/v1/users/me/gift-points", token).andExpect(jsonPath("$.balance").value(balance - 100));
        post("/api/v1/orders/" + orderId + "/cancel", token, null).andExpect(status().isOk());
        get("/api/v1/users/me/gift-points", token).andExpect(jsonPath("$.balance").value(balance));
    }

    @Test
    void unpaidOrdersAreReleasedAfter30Minutes() throws Exception {
        String token = registerAndLogin();
        long book = bookId("Joy of Minimalism");
        addToCart(token, book, 1);
        int before = jdbc.queryForObject("select stock from books where id=?", Integer.class, book);
        long orderId = placeOrder(token, addAddress(token), 0);
        jdbc.update("update orders set placed_at = placed_at - interval '31 minutes' where id=?", orderId);
        assertThat(releaseJob.release()).isGreaterThanOrEqualTo(1);
        get("/api/v1/orders/" + orderId, token).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(jdbc.queryForObject("select stock from books where id=?", Integer.class, book)).isEqualTo(before);
    }

    @Test
    void concurrentCheckoutsNeverOversell() throws Exception {
        long book = bookId("The Lost Kitten");
        jdbc.update("update books set stock=1 where id=?", book);
        String[] tokens = {registerAndLogin(), registerAndLogin(), registerAndLogin(), registerAndLogin()};
        long[] addresses = new long[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            addToCart(tokens[i], book, 1);
            addresses[i] = addAddress(tokens[i]);
        }
        var pool = java.util.concurrent.Executors.newFixedThreadPool(tokens.length);
        var latch = new java.util.concurrent.CountDownLatch(1);
        var futures = new java.util.ArrayList<java.util.concurrent.Future<Integer>>();
        for (int i = 0; i < tokens.length; i++) {
            final int n = i;
            futures.add(pool.submit(() -> {
                latch.await();
                return post("/api/v1/orders", tokens[n], "{\"addressId\":%d}".formatted(addresses[n]))
                        .andReturn().getResponse().getStatus();
            }));
        }
        latch.countDown();
        int created = 0, conflicts = 0;
        for (var f : futures) {
            int s = f.get();
            if (s == 201) created++;
            else if (s == 409) conflicts++;
        }
        pool.shutdown();
        try {
            assertThat(created).isEqualTo(1);
            assertThat(conflicts).isEqualTo(tokens.length - 1);
            assertThat(jdbc.queryForObject("select stock from books where id=?", Integer.class, book)).isZero();
        } finally {
            jdbc.update("update books set stock=20 where id=?", book);
        }
    }

    // ---------- security ----------
    @Test
    void protectedEndpointsRequireTokenInErrorFormat() throws Exception {
        get("/api/v1/cart", null).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.path").value("/api/v1/cart"))
                .andExpect(jsonPath("$.timestamp").exists());
        get("/api/v1/books", null).andExpect(status().isOk()); // public
    }

    @Test
    void badPasswordIsRejected() throws Exception {
        post("/api/v1/auth/login", null, "{\"email\":\"demo@bookworm.com\",\"password\":\"wrong\"}")
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void customerCannotWriteCatalogButAdminCan() throws Exception {
        String customer = registerAndLogin();
        mvc.perform(patch("/api/v1/books/1/stock").header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stock\":5}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        String admin = body(post("/api/v1/auth/login", null,
                "{\"email\":\"admin@bookworm.com\",\"password\":\"Admin@123\"}").andExpect(status().isOk()))
                .get("accessToken").asText();
        long book = bookId("Joy of Minimalism");
        mvc.perform(patch("/api/v1/books/" + book + "/stock").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stock\":60}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(60));
    }

    // ---------- catalogue ----------
    @Test
    void catalogueFiltersSortsAndSections() throws Exception {
        get("/api/v1/categories", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(19));
        JsonNode cheap = body(get("/api/v1/books?maxPrice=200&sort=price_asc", null).andExpect(status().isOk()));
        double last = 0;
        for (JsonNode b : cheap.get("content")) {
            assertThat(b.get("price").asDouble()).isLessThanOrEqualTo(200).isGreaterThanOrEqualTo(last);
            last = b.get("price").asDouble();
        }
        get("/api/v1/books?format=EBOOK", null).andExpect(jsonPath("$.content[*].format",
                org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("EBOOK"))));
        get("/api/v1/books?q=daniel", null).andExpect(jsonPath("$.totalElements").value(2)); // author search
        get("/api/v1/books?sort=bogus", null).andExpect(status().isBadRequest());
        long joy = bookId("Joy of Minimalism");
        JsonNode related = body(get("/api/v1/books/" + joy + "/related", null).andExpect(status().isOk()));
        assertThat(related.size()).isBetween(1, 6);
        for (JsonNode r : related) assertThat(r.get("id").asLong()).isNotEqualTo(joy);
        get("/api/v1/books/sections/bestsellers", null).andExpect(jsonPath("$.length()").value(10));
        get("/api/v1/books/sections/new-launches", null).andExpect(jsonPath("$[0].title").value("The Lost Kitten"));
        get("/api/v1/recommendations", null).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(10));
        get("/api/v1/books/999999", null).andExpect(status().isNotFound());
    }

    @Test
    void wishlistAddIsIdempotent() throws Exception {
        String token = registerAndLogin();
        long book = bookId("Joy of Minimalism");
        post("/api/v1/wishlist/" + book, token, null).andExpect(status().isNoContent());
        post("/api/v1/wishlist/" + book, token, null).andExpect(status().isNoContent());
        get("/api/v1/wishlist", token).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(delete("/api/v1/wishlist/" + book).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        get("/api/v1/wishlist", token).andExpect(jsonPath("$.length()").value(0));
    }
}
