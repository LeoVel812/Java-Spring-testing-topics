package com.lv.ui.controllers;

import com.lv.ui.response.UserRest;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.lv.security.SecurityConstants.HEADER_STRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT // the port is the same as in the application.properties
//@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT // the port is the same as in the application.properties
// Fist way:
//        , properties = {"server.port=8887", "hostname=192.168.0.2"} // this overrides the port in the application.properties
)
// Second way:
@TestPropertySource(locations = "classpath:application-test.properties")
// Third way:
//       , properties = {"server.port=8885"}
//)
@AutoConfigureTestRestTemplate
// To keep data from createUser
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
// To keep data between tests(keep authorizationToken value from test 4 and use it on 5):
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Slf4j
@Tag("h2-test")
class UsersControllerIntegrationTest {

    @Value("${server.port}")
    private int port;

    @LocalServerPort
    private int localServerPort;

    @Autowired
    private TestRestTemplate testRestTemplate;

    private String authorizationToken;

    @Test
    @Order(1)
    void showPorts() {
        log.info("server.port: {}", port);
        log.info("current local server port being used: {}", localServerPort);
    }

    @Test
    @DisplayName("User can be created")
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
    @DisplayName("GET /users requires a JWT")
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

    // When all the methods of this test class are run
    // sometimes they will pass, when the order coincides as first create and then check login
    // to make sure always pass, order their execution or setup a @DirtiesContext(prepopulate the DB)
    @Test
    @DisplayName("/login with valid JWT")
    @Order(4)
    void testUserLogin_whenValidJWT_returnsJWTinAuthorizationHeader() throws JSONException {
        // Arrange
//        String loginCredentials = """
//                {
//                    "email":"leonvel@test.com",
//                    "password":"dummyPsswd"
//                }
//                """;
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
    @DisplayName("GET /users works")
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
