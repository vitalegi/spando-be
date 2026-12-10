package it.vitalegi.spando.auth;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

/** Senza il profilo sandbox l'header X-Sandbox-User non autentica nessuno: il login simulato non esiste nelle build normali. */
@QuarkusTest
class SandboxLoginTest {

    @Test
    void given_sandboxDisabled_when_headerIsSent_then_requestIsUnauthorized() {
        // given / when / then
        given().header("X-Sandbox-User", "alice").when().get("/days").then().statusCode(401);
    }
}
