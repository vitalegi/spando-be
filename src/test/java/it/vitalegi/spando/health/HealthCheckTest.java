package it.vitalegi.spando.health;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

@QuarkusTest
class HealthCheckTest {

    @Test
    void given_runningApp_when_getLiveness_then_up() {
        // given / when / then
        given().when().get("/q/health/live").then().statusCode(200);
    }

    @Test
    void given_runningApp_when_getReadiness_then_up() {
        // given / when / then
        given().when().get("/q/health/ready").then().statusCode(200);
    }
}
