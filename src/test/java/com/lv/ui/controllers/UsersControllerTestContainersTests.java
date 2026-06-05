package com.lv.ui.controllers;

import com.lv.ui.response.UserRest;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.lv.security.SecurityConstants.HEADER_STRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Testcontainers
@Tag("containers")
class UsersControllerTestContainersTests {
    @Autowired
    private TestRestTemplate testRestTemplate;
    private String authorizationToken;


    //only one container for the whole lifecycle of the test class
    @Container
    // Second way: use annotation
    @ServiceConnection
    private static final MySQLContainer mySQLContainer = new MySQLContainer("mysql:9.7.0")
            .withDatabaseName("photo_app_db")
            .withUsername("leonvel")
            .withPassword("leonvel");

    // start manually the container to make sure that tests are executed when the container is ready
    static {
        mySQLContainer.start();
    }

    // First way: properties will be manually overridden
//    @DynamicPropertySource
//    private static void overrideProps(DynamicPropertyRegistry registry) {
//        mySQLContainer.start();
//        registry.add("spring.datasource.url", mySQLContainer::getJdbcUrl);
//        registry.add("spring.datasource.username", mySQLContainer::getUsername);
//        registry.add("spring.datasource.password", mySQLContainer::getPassword);
//    }

    @Test
    @DisplayName("Container is running")
    @Order(1)
    void testContainerIsRunning() {
        assertTrue(mySQLContainer.isCreated(), "Container should be created");
        assertTrue(mySQLContainer.isRunning(), "Container should be running");
    }

    @Test
    @DisplayName("TestContainers: User can be created")
    @Order(2)
    void testCreateUser_whenValidDetails_returnUserDetails() throws JSONException {
        // Arrange:
        JSONObject userData = new JSONObject();
        userData.put("firstName", "Leon");
        userData.put("lastName", "Vel");
        userData.put("email", "leonvel@test.com");
        userData.put("password", "dummyPsswd");
        userData.put("repeatPassword", "dummyPsswd");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<String> request = new HttpEntity<>(userData.toString(), headers);
        // Act:
        ResponseEntity<UserRest> createdUserDetailsEntity = testRestTemplate.postForEntity("/users", request, UserRest.class);
        UserRest createdUserDetails = createdUserDetailsEntity.getBody();

        // Assert:
        assertEquals(userData.getString("firstName"),
                Optional.ofNullable(createdUserDetails).map(UserRest::getFirstName).orElse(null),
                "First name should match");
        assertEquals(userData.getString("lastName"),
                Optional.ofNullable(createdUserDetails).map(UserRest::getLastName).orElse(null),
                "Last name should match");
        assertEquals(userData.getString("email"),
                Optional.ofNullable(createdUserDetails).map(UserRest::getEmail).orElse(null),
                "Email should match");
        assertFalse(Objects.requireNonNull(Optional.ofNullable(createdUserDetails).map(UserRest::getUserId).map(String::trim).orElse(null)).isEmpty(),
                "User ID should not be empty");

    }

    @Test
    @DisplayName("TestContainers: GET /users requires a JWT")
    @Order(3)
    void testGetUsers_whenMissingJWT_returns403Forbidden() {
        // Arrange
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        HttpEntity<String> request = new HttpEntity<>(headers);

        // Act
        ResponseEntity<List<UserRest>> response = testRestTemplate.exchange("/users",
                HttpMethod.GET,
                request,
                new ParameterizedTypeReference<List<UserRest>>() {
                });

        // Assert
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode(), "When JWT is missing, should return 403");

    }

    @Test
    @DisplayName("TestContainers: /login with valid JWT")
    @Order(4)
    void testUserLogin_whenValidJWT_returnsJWTinAuthorizationHeader() throws JSONException {
        // Arrange

        JSONObject loginCred = new JSONObject();
        loginCred.put("email", "leonvel@test.com");
        loginCred.put("password", "dummyPsswd");

        HttpEntity<String> request = new HttpEntity<>(loginCred.toString());
        // Act
        ResponseEntity<Void> voidResponseEntity = testRestTemplate.postForEntity("/users/login",
                request,
                Void.class);
        authorizationToken = voidResponseEntity.getHeaders().getValuesAsList(HEADER_STRING.getValue()).getFirst();

        // Assert
        assertEquals(HttpStatus.OK,
                voidResponseEntity.getStatusCode(),
                "Login with valid credentials should return 200 OK");

        assertNotNull(authorizationToken,
                "Response should contain Authorization header with JWT");

        assertNotNull(voidResponseEntity.getHeaders().getValuesAsList("UserID").getFirst(),
                "Response should contain UserID in response header");

    }

    @Test
    @DisplayName("TestContainers: GET /users works")
    @Order(5)
    void testGetUsers_whenValidJWT_returnsListOfUsers() throws JSONException {
        // Arrange
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.setBearerAuth(authorizationToken);

        // Act
        ResponseEntity<List<UserRest>> response = testRestTemplate.exchange("/users",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<List<UserRest>>() {
                });

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode(),
                "When valid JWT is provided, should return 200 OK");

        assertFalse(response.getBody() == null || response.getBody().isEmpty(),
                "Response should contain a list of users");
    }
}
