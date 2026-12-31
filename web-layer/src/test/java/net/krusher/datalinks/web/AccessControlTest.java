package net.krusher.datalinks.web;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import net.krusher.datalinks.domain.model.user.User;
import net.krusher.datalinks.domain.model.user.UserLevel;
import net.krusher.datalinks.engineering.model.domain.user.UserService;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class AccessControlTest {

    private static final String SECRET = "zebrasecret";

    @Inject
    UserService userService;

    /** Stored with the legacy SHA-256 scheme, to also cover the upgrade on login. */
    private void createUser(String name, UserLevel level) {
        QuarkusTransaction.requiringNew().run(() -> userService.save(User.builder()
                .username(name).level(level).email(name + "@example.com").language("en")
                .salt("s").password(DigestUtils.sha256Hex("s" + "password1")).build()));
    }

    private static String login(String name, String password) {
        return given().body("{\"username\":\"" + name + "\",\"password\":\"" + password + "\"}")
                .post("/user/login").then().statusCode(200).extract().asString().replace("\"", "");
    }

    private static RequestSpecification as(String token) {
        return given().header("Authorization", "Bearer " + token);
    }

    @Test
    void restrictedPagesAndSessions() {
        createUser("boss", UserLevel.ADMIN);
        createUser("pleb", UserLevel.USER);
        String admin = login("boss", "password1");
        String user = login("pleb", "password1");
        assertEquals("$2a$", QuarkusTransaction.requiringNew().call(
                () -> userService.getByUsername("boss").orElseThrow().getPassword().substring(0, 4)));

        as(admin).body("{\"content\":\"<p onclick=x()> " + SECRET + " <script>x()</script></p>\"}")
                .put("/page/Hidden").then().statusCode(204);
        as(admin).get("/page/Hidden").then().statusCode(200)
                .body(containsString(SECRET)).body(not(containsString("onclick"))).body(not(containsString("<script")));
        String editId = as(admin).get("/page/-edits/Hidden").then().statusCode(200).extract().path("[0].id");

        // An empty level must mean "no block", not "open to guests".
        as(admin).contentType("text/plain").post("/page/block/Hidden?readBlock=10&writeBlock=").then().statusCode(200);
        as(admin).get("/page/Hidden").then().body("editBlock", org.hamcrest.Matchers.nullValue());

        for (RequestSpecification who : new RequestSpecification[]{given(), as(user)}) {
            given().spec(who).get("/page/Hidden").then().statusCode(403);
        }
        given().get("/page/-short/Hidden").then().statusCode(403);
        given().get("/page/-edits/Hidden").then().statusCode(403);
        given().get("/page/-edit/" + editId).then().statusCode(403);
        given().get("/page/-randomPage").then().statusCode(404);
        for (String path : new String[]{"/page/-contributions/boss", "/search/full/" + SECRET, "/search/titleSearch/Hidden"}) {
            given().get(path).then().statusCode(200).body(not(containsString("Hidden"))).body(not(containsString(SECRET)));
            as(admin).get(path).then().statusCode(200).body(containsString("Hidden"));
        }
        for (String path : new String[]{"/page/newPages", "/page/recentChanges"}) {
            given().body("{\"page\":0,\"pageSize\":10}").post(path).then().statusCode(200).body(not(containsString("Hidden")));
            as(admin).body("{\"page\":0,\"pageSize\":10}").post(path).then().statusCode(200).body(containsString("Hidden"));
        }
        as(user).body("{\"content\":\"overwritten\"}").put("/page/Hidden").then().statusCode(403);

        // Password change ends the other sessions; logout ends the current one.
        String second = login("boss", "password1");
        as(admin).body("short").post("/user/passwordChange").then().statusCode(400);
        as(admin).body("password2").post("/user/passwordChange").then().statusCode(200);
        as(second).get("/user/me").then().statusCode(404);
        as(admin).get("/user/me").then().statusCode(200).body("username", org.hamcrest.Matchers.equalTo("boss"));
        as(admin).post("/user/logout").then().statusCode(200);
        as(admin).get("/user/me").then().statusCode(404);
    }
}
