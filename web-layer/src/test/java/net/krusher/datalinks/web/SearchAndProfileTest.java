package net.krusher.datalinks.web;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import net.krusher.datalinks.domain.model.user.User;
import net.krusher.datalinks.domain.model.user.UserLevel;
import net.krusher.datalinks.engineering.model.domain.user.UserService;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class SearchAndProfileTest {

    @Inject
    UserService userService;

    private String createAndLogin(String name, UserLevel level) {
        QuarkusTransaction.requiringNew().run(() -> userService.save(User.builder()
                .username(name).level(level).email(name + "@example.com").language("en")
                .salt("s").password(DigestUtils.sha256Hex("s" + "password1")).build()));
        return "Bearer " + given().body("{\"username\":\"" + name + "\",\"password\":\"password1\"}")
                .post("/user/login").then().statusCode(200).extract().asString().replace("\"", "");
    }

    @Test
    void wordsNextToMarkupAndPunctuationAreFound() {
        String token = createAndLogin("searcher", UserLevel.ADMIN);
        given().header("Authorization", token)
                .body("{\"content\":\"<p>Aquí empieza. ¿Quién?</p><ul><li>primero</li><li>segundo</li></ul>\"}")
                .put("/page/Palabras").then().statusCode(204);

        for (String word : new String[]{"Aquí", "aqui", "Quién", "primero", "segundo"}) {
            given().get("/search/full/{word}", word).then().statusCode(200).body("title", hasItem("Palabras"));
        }
        given().get("/search/full/li").then().statusCode(200).body(not(containsString("Palabras")));
    }

    @Test
    void emailIsOnlyShownToItsOwner() {
        String owner = createAndLogin("owner", UserLevel.USER);
        String other = createAndLogin("other", UserLevel.ADMIN);

        given().header("Authorization", owner).get("/user/owner/get").then().statusCode(200)
                .body("email", org.hamcrest.Matchers.equalTo("owner@example.com"))
                .body("creationDate", org.hamcrest.Matchers.anyOf(org.hamcrest.Matchers.nullValue(), instanceOf(String.class)))
                .body(not(containsString("password")));
        given().header("Authorization", other).get("/user/owner/get").then().statusCode(200).body("$", not(hasKey("email")));
        given().get("/user/owner/get").then().statusCode(200).body("$", not(hasKey("email")));
    }
}
