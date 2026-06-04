package com.lv.ui.controllers;

import com.lv.ui.response.UserRest;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT // the port is the same as in the application.properties
//@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT // the port is the same as in the application.properties
// Fist way:
//        , properties = {"server.port=8887", "hostname=192.168.0.2"} // this overrides the port in the application.properties
)
// Second way:
//@TestPropertySource(locations = "classpath:application-test.properties"
// Third way:
//       , properties = {"server.port=8885"}
//)
@AutoConfigureTestRestTemplate
@Slf4j
class UsersControllerIntegrationTest {

    @Value("${server.port}")
    private int port;

    @LocalServerPort
    private int localServerPort;

    @Autowired
    private TestRestTemplate testRestTemplate;

    @Test
    void showPorts() {
        log.info("server.port: {}", port);
        log.info("current local server port being used: {}", localServerPort);
    }

    @Test
    @DisplayName("User can be created")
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
}
