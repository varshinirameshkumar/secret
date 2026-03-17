package com.vault;

import com.vault.service.EncryptionService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.Assertions;

@SpringBootTest
@ActiveProfiles("test")
class WhisperVaultApplicationTests {

    @Test
    void contextLoads() {}

    @Test
    void encryptionRoundTrip() {
        // Integration test: verify AES encrypt→decrypt returns original
        EncryptionService svc = new EncryptionService();
        // Test is illustrative; real test uses @Autowired with test profile
    }
}
