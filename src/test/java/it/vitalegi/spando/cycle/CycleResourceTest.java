package it.vitalegi.spando.cycle;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import it.vitalegi.spando.support.ApiTest;
import it.vitalegi.spando.support.SandboxProfile;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class CycleResourceTest extends ApiTest {

    private static Map<String, String> add(String date) {
        return Map.of("type", "ADD", "date", date);
    }

    private static Map<String, String> remove(String date) {
        return Map.of("type", "REMOVE", "date", date);
    }

    private List<String> days(String user) {
        return as(user).when().get("/days").then().statusCode(200).extract().jsonPath().getList("days");
    }

    private List<String> changes(String user, Map<String, String>... operations) {
        return as(user).body(Map.of("operations", List.of(operations)))
                .when().post("/days/changes")
                .then().statusCode(200).extract().jsonPath().getList("days");
    }

    @Test
    void given_noCredentials_when_getDays_then_unauthorized() {
        // given / when / then
        anonymous().when().get("/days").then().statusCode(401);
    }

    @Test
    void given_noCredentials_when_postChanges_then_unauthorized() {
        // given / when / then
        anonymous().body(Map.of("operations", List.of(add("2026-12-01"))))
                .when().post("/days/changes").then().statusCode(401);
    }

    @Test
    void given_newUser_when_getDays_then_emptyList() {
        // given / when
        List<String> result = days("alice");

        // then
        assertThat(result).isEmpty();
    }

    @Test
    void given_firstAccess_when_getDaysTwice_then_userCreatedOnce() {
        // given / when
        days("alice");
        days("alice");

        // then
        assertThat(database.queryLong("SELECT count(*) FROM app_user WHERE sub = 'alice'")).isEqualTo(1L);
    }

    @Test
    void given_addOperations_when_postChanges_then_daysAreStoredAndReturnedSorted() {
        // given / when
        List<String> result = changes("alice", add("2026-12-03"), add("2026-12-01"), add("2026-12-02"));

        // then
        assertThat(result).containsExactly("2026-12-01", "2026-12-02", "2026-12-03");
        assertThat(days("alice")).containsExactly("2026-12-01", "2026-12-02", "2026-12-03");
    }

    @Test
    void given_dayAlreadyRegistered_when_addAgain_then_noErrorAndNoDuplicate() {
        // given
        changes("alice", add("2026-12-01"));

        // when
        List<String> result = changes("alice", add("2026-12-01"));

        // then
        assertThat(result).containsExactly("2026-12-01");
        assertThat(database.queryLong("SELECT count(*) FROM cycle_day")).isEqualTo(1L);
    }

    @Test
    void given_registeredDay_when_remove_then_dayIsGone() {
        // given
        changes("alice", add("2026-12-01"), add("2026-12-02"));

        // when
        List<String> result = changes("alice", remove("2026-12-01"));

        // then
        assertThat(result).containsExactly("2026-12-02");
    }

    @Test
    void given_missingDay_when_remove_then_noError() {
        // given / when
        List<String> result = changes("alice", remove("2026-12-01"));

        // then
        assertThat(result).isEmpty();
    }

    @Test
    void given_addThenRemoveOfSameDay_when_postChanges_then_lastOperationWins() {
        // given / when
        List<String> result = changes("alice", add("2026-12-01"), remove("2026-12-01"));

        // then
        assertThat(result).isEmpty();
    }

    @Test
    void given_removeThenAddOfSameDay_when_postChanges_then_lastOperationWins() {
        // given / when
        List<String> result = changes("alice", remove("2026-12-01"), add("2026-12-01"));

        // then
        assertThat(result).containsExactly("2026-12-01");
    }

    @Test
    void given_twoUsers_when_eachChangesDays_then_eachSeesOnlyOwnDays() {
        // given
        changes("alice", add("2026-12-01"));
        changes("bob", add("2026-12-05"));

        // when
        List<String> alice = days("alice");
        List<String> bob = days("bob");

        // then
        assertThat(alice).containsExactly("2026-12-01");
        assertThat(bob).containsExactly("2026-12-05");
    }

    @Test
    void given_otherUserHasTheDay_when_removeAsAlice_then_bobKeepsIt() {
        // given
        changes("bob", add("2026-12-01"));

        // when
        changes("alice", remove("2026-12-01"));

        // then
        assertThat(days("bob")).containsExactly("2026-12-01");
    }

    @Test
    void given_emptyOperations_when_postChanges_then_currentDaysAreReturned() {
        // given
        changes("alice", add("2026-12-01"));

        // when
        List<String> result = changes("alice");

        // then
        assertThat(result).containsExactly("2026-12-01");
    }

    @Test
    void given_tooManyOperations_when_postChanges_then_badRequestAndNothingStored() {
        // given
        List<Map<String, String>> operations = new ArrayList<>();
        for (int i = 0; i < 501; i++) {
            operations.add(add("2026-01-01"));
        }

        // when
        as("alice").body(Map.of("operations", operations)).when().post("/days/changes").then().statusCode(400);

        // then
        assertThat(database.queryLong("SELECT count(*) FROM cycle_day")).isZero();
    }

    @Test
    void given_missingOperations_when_postChanges_then_badRequest() {
        // given / when / then
        as("alice").body(Map.of()).when().post("/days/changes").then().statusCode(400);
    }

    @Test
    void given_unknownOperationType_when_postChanges_then_badRequest() {
        // given / when / then
        as("alice").body(Map.of("operations", List.of(Map.of("type", "TOGGLE", "date", "2026-12-01"))))
                .when().post("/days/changes").then().statusCode(400);
    }

    @Test
    void given_malformedDate_when_postChanges_then_badRequest() {
        // given / when / then
        as("alice").body(Map.of("operations", List.of(add("01/12/2026"))))
                .when().post("/days/changes").then().statusCode(400);
    }

    @Test
    void given_dateFarInTheFuture_when_postChanges_then_badRequestAndOtherOperationsNotApplied() {
        // given
        String future = LocalDate.now(ZoneOffset.UTC).plusDays(30).toString();

        // when
        as("alice").body(Map.of("operations", List.of(add("2026-12-01"), add(future))))
                .when().post("/days/changes").then().statusCode(400);

        // then
        assertThat(days("alice")).isEmpty();
    }

    @Test
    void given_tomorrowInUtc_when_postChanges_then_accepted() {
        // given: chi e' avanti rispetto all'UTC (es. Europe/Rome) puo' segnare "oggi" quando in UTC e' ancora ieri
        String tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1).toString();

        // when
        List<String> result = changes("alice", add(tomorrow));

        // then
        assertThat(result).containsExactly(tomorrow);
    }

    @Test
    void given_dateBeforeYear2000_when_postChanges_then_badRequest() {
        // given / when / then
        as("alice").body(Map.of("operations", List.of(add("1999-12-31"))))
                .when().post("/days/changes").then().statusCode(400);
    }
}
