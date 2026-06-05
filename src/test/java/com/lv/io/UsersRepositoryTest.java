package com.lv.io;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@TestPropertySource(locations = "classpath:application-test.properties")
@Tag("h2-test")
class UsersRepositoryTest {
    @Autowired
    private TestEntityManager testEntityManager;
    @Autowired
    private UsersRepository usersRepository;

    private UserEntity user;
    private UserEntity user2;
    private String userId2;

    @BeforeEach
    void setUp() {
        user = new UserEntity();
        user.setUserId(UUID.randomUUID().toString());
        user.setFirstName("Leon");
        user.setLastName("Vel");
        user.setEmail("leonvel@test.com");
        user.setEncryptedPassword("encryptedPassword");
        testEntityManager.persistAndFlush(user);

        user2 = new UserEntity();
        userId2 = "UserId2";
        user2.setUserId(userId2);
        user2.setFirstName("Leo");
        user2.setLastName("Luna");
        user2.setEmail("leoluna@test.com");
        user2.setEncryptedPassword("encryptedPassword2");
        testEntityManager.persistAndFlush(user2);
    }


    @Test
    void testFindByEmail_whenGivenCorrectEmail_returnsUserEntity() {
        // Arrange
        // Act
        UserEntity storedUser = usersRepository.findByEmail(user.getEmail());

        // Assert
        assertEquals(user.getEmail(), storedUser.getEmail());
    }

    @Test
    void testFindByUserId_whenGivenCorrectUserId_returnsUserEntity() {
        // Arrange
        // Act
        UserEntity storedUser = usersRepository.findByUserId(userId2);

        // Assert
        assertNotNull(storedUser);
        assertEquals(userId2, storedUser.getUserId());
    }

    @Test
    void testFindUsersWithEmailEndsWith_whenGivenCorrectEmailDomain_returnsListOfUsers() {
        // Arrange
        UserEntity newUserDiffDomain = new UserEntity();
        newUserDiffDomain.setUserId(UUID.randomUUID().toString());
        newUserDiffDomain.setFirstName("Leon");
        newUserDiffDomain.setLastName("Vel");
        newUserDiffDomain.setEmail("leonvel@mail.com");
        newUserDiffDomain.setEncryptedPassword("encryptedPassword");
        testEntityManager.persistAndFlush(newUserDiffDomain);

        String emailDomain = "@test.com";

        // Act
        List<UserEntity> usersWithEmailDomain = usersRepository.findUsersWithEmailEndingWith(emailDomain);

        // Assert
        assertEquals(2, usersWithEmailDomain.size());
        assertTrue(usersWithEmailDomain.stream()
                .allMatch(foundUser -> foundUser.getEmail().endsWith(emailDomain)));
    }
}
