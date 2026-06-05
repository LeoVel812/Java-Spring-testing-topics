package com.lv.ui.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.RequestBuilder;
import tools.jackson.databind.ObjectMapper;
import com.lv.service.UsersService;
import com.lv.shared.UserDto;
import com.lv.ui.request.UserDetailsRequestModel;
import com.lv.ui.response.UserRest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Only UsersController endpoints
@WebMvcTest(controllers = UsersController.class) // use only this to enable web layer tests (slice test)
//        ,excludeAutoConfiguration = {
//                SecurityAutoConfiguration.class,
//                UserDetailsServiceAutoConfiguration.class,
//                SecurityFilterAutoConfiguration.class
//        })
//Without Spring Security another way:
@AutoConfigureMockMvc(addFilters = false)
// use only this to enable web layer tests (slice test), this disables all filters correctly
// MockitoBean class level: and also add @Autowired to the intended bean
//@MockitoBean(types = {UsersServiceImpl.class})
@TestPropertySource(locations = "classpath:application-test.properties")
@Tag("h2-test")
class UsersControllerWebLayerTest {
    @Autowired
    private MockMvc mockMvc;

    //Mock vs MockitoBean(MockBean), the only difference is that MockitoBean will be mocked and added to the Spring Context
    //@MockBean // this is deprecated
    // these both are for mocking dependencies of this layer
    // we don't need the dependency behavior
    @MockitoBean
//    @Autowired
    private UsersService usersService;

    @Autowired
    private ObjectMapper objectMapper;

    private UserDetailsRequestModel userDetailsRequestModel;

    @BeforeEach
    void setUp() {
        userDetailsRequestModel = UserDetailsRequestModel.builder()
                .firstName("Leon")
                .lastName("Vel")
                .email("leonvel@test.com")
                .password("dummyPsswd")
                .repeatPassword("dummyPsswd")
                .build();
    }


    @Test
    @DisplayName("Test for POST /users endpoint, a user should be created")
    void testCreateUser_whenValidUseDetails_userGetsCreated() throws Exception {
        // Arrange:

//        UserDto userDto = UserDto.builder()
//                .firstName("Leon")
//                .lastName("Vel")
//                .email("leonvel@test.com")
//                .userId(UUID.randomUUID().toString())
//                .build();

        UserDto userDto = new ModelMapper().map(userDetailsRequestModel, UserDto.class);
        userDto.setUserId(UUID.randomUUID().toString());

        // Use any() because the controller creates its own instance of UserDto via ModelMapper
        when(usersService.createUser(any(UserDto.class))).thenReturn(userDto);

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userDetailsRequestModel));

        // Act:
        MvcResult mvcResult = mockMvc.perform(requestBuilder).andReturn();
        String contentAsString = mvcResult.getResponse().getContentAsString();
        UserRest createdUser = objectMapper.readValue(contentAsString, UserRest.class);
        // another way:
//        mockMvc.perform(requestBuilder)
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.firstName").value(userDetailsRequestModel.getFirstName()))
//                .andExpect(jsonPath("$.lastName").value(userDetailsRequestModel.getLastName()))
//                .andExpect(jsonPath("$.email").value(userDetailsRequestModel.getEmail()))
//                .andExpect(jsonPath("$.userId").exists());

        // Assert:
        assertEquals(userDetailsRequestModel.getFirstName(), createdUser.getFirstName(), "First name doesn't match");
        assertEquals(userDetailsRequestModel.getLastName(), createdUser.getLastName(), "Last name doesn't match");
        assertEquals(userDetailsRequestModel.getEmail(), createdUser.getEmail(), "Email doesn't match");
        assertFalse(createdUser.getUserId().isEmpty(), "User ID is empty");
    }

    @ParameterizedTest(name = "{index} => {0}")
    @MethodSource("provideInvalidUserDetails")
    @DisplayName("Test /users with invalid input - Should return 400 Bad Request")
    void testCreateUser_whenInputIsInvalid_returns400BadRequest(String description, UserDetailsRequestModel invalidModel) throws Exception {
        // Arrange & Act
        RequestBuilder requestBuilder = MockMvcRequestBuilders.post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidModel));

        // Assert
        mockMvc.perform(requestBuilder)
                .andExpect(status().isBadRequest());
    }

    private static Stream<Arguments> provideInvalidUserDetails() {
        UserDetailsRequestModel base = UserDetailsRequestModel.builder()
                .firstName("Leon")
                .lastName("Vel")
                .email("leonvel@test.com")
                .password("password123")
                .repeatPassword("password123")
                .build();

        return Stream.of(
                Arguments.of("First name too short", copyWith(base, m -> m.setFirstName("L"))),
                Arguments.of("Last name too short", copyWith(base, m -> m.setLastName("V"))),
                Arguments.of("Email format invalid", copyWith(base, m -> m.setEmail("not-an-email"))),
                Arguments.of("Password too short", copyWith(base, m -> m.setPassword("short"))),
                Arguments.of("Password too long", copyWith(base, m -> m.setPassword("thisPasswordIsWayTooLongToBeValidForThisSystem")))
        );
    }

    private static UserDetailsRequestModel copyWith(UserDetailsRequestModel base, Consumer<UserDetailsRequestModel> modifier) {
        UserDetailsRequestModel copy = UserDetailsRequestModel.builder()
                .firstName(base.getFirstName()).lastName(base.getLastName())
                .email(base.getEmail()).password(base.getPassword())
                .repeatPassword(base.getRepeatPassword()).build();
        modifier.accept(copy);
        return copy;
    }
}
