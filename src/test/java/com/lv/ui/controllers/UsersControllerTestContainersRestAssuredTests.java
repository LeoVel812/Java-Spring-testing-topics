package com.lv.ui.controllers;


import com.lv.ui.request.UserDetailsRequestModel;
import com.lv.ui.response.UserRest;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.http.Header;
import io.restassured.http.Headers;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import org.springframework.http.HttpStatus;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;


import java.util.List;
import java.util.Map;

import static com.lv.security.SecurityConstants.HEADER_STRING;
import static com.lv.security.SecurityConstants.TOKEN_PREFIX;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Testcontainers
@Tag("containers")
class UsersControllerTestContainersRestAssuredTests {


    //only one container for the whole lifecycle of the test class
    @Container
    @ServiceConnection
    private static final MySQLContainer mySQLContainer = new MySQLContainer("mysql:9.7.0")
            .withDatabaseName("photo_app_db")
            .withUsername("leonvel")
            .withPassword("leonvel");

    // start manually the container to make sure that tests are executed when the container is ready
    static {
        mySQLContainer.start();
    }

    @LocalServerPort
    private int port;

    private UserDetailsRequestModel newUser;
//    private Headers headers;

    // Enable logging for all requests and responses
    private final RequestLoggingFilter requestLoggingFilter = RequestLoggingFilter.with(LogDetail.ALL);
    private final ResponseLoggingFilter responseLoggingFilter = new ResponseLoggingFilter(LogDetail.ALL);

    private String userId;
    private String token;

    @BeforeAll
    void setup() {
        // Set up Rest-Assured base URI and port
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port; // port is injected by @LocalServerPort
        newUser = UserDetailsRequestModel.builder()
                .firstName("Leon")
                .lastName("Vel")
                .email("leonvel@test.com")
                .password("password123")
                .repeatPassword("password123")
                .build();
//        headers = new Headers(List.of(
//                new Header("Content-Type", "application/json"),
//                new Header("Accept", "application/json")));

        // Enable logging for all requests and responses
        RestAssured.filters(requestLoggingFilter, responseLoggingFilter);
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();

        // Global specifications:
        RestAssured.requestSpecification = new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
//                .addFilter(requestLoggingFilter)
//                .addFilter(responseLoggingFilter)
//                .addFilter(new ResponseLoggingFilter())
                .build();
//        RestAssured.responseSpecification = new ResponseSpecBuilder()
//                .expectStatusCode(anyOf(is(HttpStatus.OK.value()), is(HttpStatus.CREATED.value())))
//                .expectResponseTime(lessThan(10000L))
////                .expectBody("firstName", notNullValue())
//                .build();
    }

    @Test
    @DisplayName("Rest-Assured: MySQL Container is running")
    @Order(1)
    void testContainerIsRunning() {
        assertTrue(mySQLContainer.isCreated(), "Container should be created");
        assertTrue(mySQLContainer.isRunning(), "Container should be running");
    }

    @Test
    @DisplayName("Rest-Assured: User can be created")
    @Order(2)
    void testCreateUser_whenValidDetails_returnUserDetails_asUserRestObj() {
        // Arrange:
        // Act:
        // Conditions
        UserRest createdUserRest = given()
//                .headers(headers)
                .body(newUser)
                // Execution
                .when()
                .post("/users")
                // Validation
                .then()
                .extract()
                .as(UserRest.class);
        // Assert:
        assertEquals(newUser.getFirstName(), createdUserRest.getFirstName(), "First name should match");
        assertEquals(newUser.getLastName(), createdUserRest.getLastName(), "Last name should match");
        assertEquals(newUser.getEmail(), createdUserRest.getEmail(), "Email should match");
    }

    @Test
    @DisplayName("Rest-Assured: User can be created")
    @Order(3)
    void testCreateUser_whenValidDetails_returnUserDetails_asRestAssuredResponse() {
        // Arrange:
        UserDetailsRequestModel newUser2 = UserDetailsRequestModel.builder()
                .firstName("Leo")
                .lastName("Luna")
                .email("leoluna@test.com")
                .password("password123")
                .repeatPassword("password123")
                .build();
        // Act:
        // Conditions
        Response response = given()
//                .headers(headers)
                .body(newUser2)
                // Execution
                .when()
                .post("/users")
                // Validation
                .then()
                .extract()
                .response();
        // Assert:
        assertEquals(HttpStatus.OK.value(), response.statusCode(), "Status code should be 200");
        assertEquals(newUser2.getFirstName(), response.jsonPath().getString("firstName"), "First name should match");
        assertEquals(newUser2.getLastName(), response.jsonPath().getString("lastName"), "Last name should match");
        assertEquals(newUser2.getEmail(), response.jsonPath().getString("email"), "Email should match");
        assertNotNull(response.jsonPath().getString("userId"), "User ID should not be null");
    }

    @Test
    @DisplayName("Rest-Assured: User can be created")
    @Order(4)
    void testCreateUser_whenValidDetails_returnUserDetails_BDDFluent() {
        // Arrange:
        UserDetailsRequestModel newUser3 = UserDetailsRequestModel.builder()
                .firstName("Lalo")
                .lastName("Luna")
                .email("laloluna@test.com")
                .password("password123")
                .repeatPassword("password123")
                .build();
        // Act:
        // Conditions
        given()
//                .log().all() //log whole request METHOD LEVEL
//                .headers(headers)
                .body(newUser3)
                // Execution
                .when()
                .post("/users")
                // Validation
                .then()
//                .log().all() //log whole response METHOD LEVEL
                .statusCode(200)
                .body("userId", notNullValue())
                .body("firstName", equalTo(newUser3.getFirstName()))
                .body("lastName", equalTo(newUser3.getLastName()))
                .body("email", equalTo(newUser3.getEmail()));

    }

    @Test
    @DisplayName("Rest-Assured: /users/login returns token and userId in headers")
    @Order(5)
    void testLogin_whenValidCredentials_returnTokenAndUserIdHeaders() {
        // Arrange:
        Map<String, String> credentials = Map.of(
                "email", newUser.getEmail(),
                "password", newUser.getPassword()
        );
        // Conditions
        Response response = given()
                .body(credentials)
                // Execution
                .when()
                .post("/users/login");

        userId = response.header("UserID");
        token = response.header(HEADER_STRING.getValue());
        // Assert:
        assertEquals(HttpStatus.OK.value(), response.statusCode(), "Status code should be 200");
        assertNotNull(token, "Response should contain Authorization header with JWT");
        assertNotNull(userId, "Response should contain UserID in response header");
    }

    @Test
    @DisplayName("Rest-Assured: with valid authentication token, returns user details")
    @Order(6)
    void testGetUser_withValidAuthenticationToken_returnsUserDetails() {
        Response response = given() // Arrange
                .pathParam("userId", this.userId)
                .header(HEADER_STRING.getValue(), TOKEN_PREFIX.getValue() + this.token) // First way
//                .auth().oauth2(this.token) // Second way
                // Execution
                .when()
                .get("/users/{userId}");// Act
        // Assert:
        assertEquals(HttpStatus.OK.value(), response.statusCode(), "Status code should be 200");
        assertEquals(this.userId, response.jsonPath().getString("userId"), "User ID should match");
        assertEquals(newUser.getEmail(), response.jsonPath().getString("email"), "Email should match");
        assertEquals(newUser.getFirstName(), response.jsonPath().getString("firstName"), "First name should match");
        assertEquals(newUser.getLastName(), response.jsonPath().getString("lastName"), "Last name should match");
    }

    @Test
    @DisplayName("Rest-Assured: with valid authentication token, returns user details")
    @Order(7)
    void testGetUser_withInvalidToken_returns403Forbidden() {
        given()
                .pathParam("userId", this.userId)
                .header(HEADER_STRING.getValue(), TOKEN_PREFIX.getValue() + "invalidToken")
                .when()
                .get("/users/{userId}")
                .then()
                .statusCode(HttpStatus.FORBIDDEN.value());
    }

    @Test
    @DisplayName("Rest-Assured: with valid authentication token, returns user list")
    @Order(8)
    void testGetUsers_withValidTokenAndQueryParams_returnsPaginatedListOfUsers() {
        given()
                .header(HEADER_STRING.getValue(), TOKEN_PREFIX.getValue() + this.token)
                .queryParam("page", 0)
                .queryParam("limit", 10)
                .when()
                .get("/users")
                .then()
                .statusCode(HttpStatus.OK.value())
                .body("size()", greaterThan(0))
                .body("[0].userId", notNullValue())
                .body("[0].email", notNullValue())
                .body("[0].firstName", notNullValue())
                .body("[0].lastName", notNullValue());
    }
}
