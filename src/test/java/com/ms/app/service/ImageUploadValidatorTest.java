package com.ms.app.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImageUploadValidatorTest {
    @Test
    void acceptsPngSignature() {
        byte[] bytes = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", bytes);

        assertEquals("image/png", ImageUploadValidator.validate(file));
    }

    @Test
    void rejectsContentWithWrongSignature() {
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", new byte[]{1, 2, 3});

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> ImageUploadValidator.validate(file));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void rejectsUnsupportedType() {
        MockMultipartFile file = new MockMultipartFile("file", "image.txt", "text/plain", new byte[]{1});

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> ImageUploadValidator.validate(file));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }
}
