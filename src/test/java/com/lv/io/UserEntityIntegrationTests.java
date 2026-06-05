package com.lv.io;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.TestPropertySource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@TestPropertySource(locations = "classpath:application-test.properties")
@Tag("h2-test")
class UserEntityIntegrationTests {

    @Autowired
    private TestEntityManager testEntityManager;

    private UserEntity userEntity;

    @BeforeEach
    void setUp() {
        userEntity = new UserEntity();
        userEntity.setUserId(UUID.randomUUID().toString());
        userEntity.setFirstName("Leon");
        userEntity.setLastName("Vel");
        userEntity.setEmail("leonvel@test.com");
        userEntity.setEncryptedPassword("encryptedPassword");
    }

    @Test
    void testUserEntity_whenValidUserDetails_shouldReturnStoredUserDetails() {
        // Arrange
        // Act
        UserEntity storedUserEntity = testEntityManager.persistAndFlush(userEntity);

        // Assert
        assertTrue(storedUserEntity.getId() > 0);
        assertEquals(userEntity.getUserId(), storedUserEntity.getUserId());
        assertEquals(userEntity.getFirstName(), storedUserEntity.getFirstName());
        assertEquals(userEntity.getLastName(), storedUserEntity.getLastName());
        assertEquals(userEntity.getEmail(), storedUserEntity.getEmail());
        assertEquals(userEntity.getEncryptedPassword(), storedUserEntity.getEncryptedPassword());
    }

    @Test
    void testUserEntity_whenFirstNameTooLong_shouldThrowAnException() {
        // Arrange
        // more than 50 chars:
        userEntity.setFirstName("ThisIsAVeryLongFirstNameThatExceedsTheMaximumAllowedLength");

        // Act & Assert
        assertThrows(PersistenceException.class, () ->
                        testEntityManager.persistAndFlush(userEntity),
                "It expects a PersistenceException");
    }

    @Test
    void testUserEntity_whenUserIdAlreadyExists_shouldThrowAnException() {
        // Arrange
        String sameId = "1";
        UserEntity newEntity = new UserEntity();
        newEntity.setUserId(sameId);//use same id of userEntity
        newEntity.setFirstName("Leon2");
        newEntity.setLastName("Vel2");
        newEntity.setEmail("leonvel2@test.com");
        newEntity.setEncryptedPassword("encryptedPassword2");
        testEntityManager.persistAndFlush(newEntity);

        // same id for a new userEntity record
        userEntity.setUserId(sameId);

        // Act & Assert
        assertThrows(PersistenceException.class, () ->
                        // persist userEntity, newEntity is already persisted and userId already exists
                        testEntityManager.persistAndFlush(userEntity),
                "It expects a PersistenceException");

    }
}
