package com.lv.ui.controllers;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import tools.jackson.databind.ObjectMapper;
import com.lv.service.UsersService;
import com.lv.shared.UserDto;
import com.lv.ui.request.UserDetailsRequestModel;
import com.lv.ui.response.UserRest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;

// Only UsersController endpoints
@WebMvcTest(controllers = UsersController.class) // use only this to enable web layer tests (slice test)
//        ,excludeAutoConfiguration = {
//                SecurityAutoConfiguration.class,
//                UserDetailsServiceAutoConfiguration.class,
//                SecurityFilterAutoConfiguration.class
//        })
//Without Spring Security another way:
@AutoConfigureMockMvc(addFilters = false) // use only this to enable web layer tests (slice test), this disables all filters correctly
// MockitoBean class level: and also add @Autowired to the intended bean
//@MockitoBean(types = {UsersServiceImpl.class})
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


    @Test
    @DisplayName("Test for POST /users endpoint, a user should be created")
    void testCreateUser_whenValidUseDetails_userGetsCreated() throws Exception {
        // Arrange:
        UserDetailsRequestModel userDetailsRequestModel = UserDetailsRequestModel.builder()
                .firstName("Leon")
                .lastName("Vel")
                .email("leonvel@test.com")
                .password("dummyPsswd")
                .repeatPassword("dummyPsswd")
                .build();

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
}
