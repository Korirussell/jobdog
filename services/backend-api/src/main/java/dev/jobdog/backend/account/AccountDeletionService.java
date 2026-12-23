package dev.jobdog.backend.account;

import dev.jobdog.backend.auth.EmailAddresses;
import dev.jobdog.backend.resume.ResumeStorageKeys;
import dev.jobdog.backend.resume.StorageService;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class AccountDeletionService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AccountDeletionService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storage;
    private final AccountRecords records;

    public AccountDeletionService(UserRepository users,
                                  PasswordEncoder passwordEncoder,
                                  StorageService storage,
                                  AccountRecords records) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.storage = storage;
        this.records = records;
    }

    public void delete(UUID userId, String confirmEmail, String password) {
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        requireConfirmation(user, confirmEmail, password);
        deleteFiles(userId);
        records.deleteAll(userId);
    }

    private void requireConfirmation(UserEntity user, String confirmEmail, String password) {
        if (!EmailAddresses.normalize(user.getEmail()).equals(EmailAddresses.normalize(confirmEmail))) {
            throw new IllegalArgumentException("Type your account email exactly to confirm.");
        }
        if (user.hasPassword() && (password == null || !passwordEncoder.matches(password, user.getPasswordHash()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That password is not correct.");
        }
    }

    private void deleteFiles(UUID userId) {
        try {
            records.findResumeStorageKeys(userId).stream()
                    .filter(ResumeStorageKeys::isStored)
                    .forEach(storage::deleteObject);
            storage.deleteAllWithPrefix(ResumeStorageKeys.folderOf(userId));
        } catch (RuntimeException exception) {
            LOGGER.error("Could not delete stored files for account {}", userId, exception);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "We could not delete your files, so your account is still here. Please try again.");
        }
    }
}
