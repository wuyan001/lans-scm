package com.lans.scm.hycsync.web;

import com.lans.scm.hycsync.auth.ChanjetTicketProtocol;
import com.lans.scm.hycsync.auth.HycAuthStateService;
import com.lans.scm.hycsync.config.HycCallbackSecurityConfig;
import com.lans.scm.hycsync.crypto.HycSecretCipher;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.service.HycConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Chanjet message receiver (Token security level "high").
 * <ul>
 *   <li>{@code POST /integration/chanjet/ticket}: decrypts {@code encryptMsg} with the message
 *       key of the tenant whose {@code appKey} the message carries. Both must match the same
 *       configuration (key AND appKey) before anything is stored. {@code APP_TICKET} updates the
 *       ticket columns only; duplicate message ids and older platform timestamps never overwrite
 *       a newer ticket; {@code APP_TEST} is acknowledged. Replies within a second with
 *       {@code {"result":"success"}}; nothing is faked on failure.</li>
 *   <li>{@code GET /CHANJET_CHECK*.txt}: serves the address-verification file issued by the
 *       Chanjet console for this application from {@code hyc.sync.callback.check-file-dir}.</li>
 * </ul>
 * No management session, no JWT: see {@link HycCallbackSecurityConfig}.
 */
@Slf4j
@RestController
public class ChanjetTicketController {
    private static final Pattern SAFE_FILE_NAME = Pattern.compile("[A-Za-z0-9_.-]+");

    private final ChanjetTicketProtocol protocol;
    private final HycConfigService configService;
    private final HycAuthStateService authStateService;
    private final HycSecretCipher cipher;
    private final Path checkFileDir;

    public ChanjetTicketController(
            ChanjetTicketProtocol protocol,
            HycConfigService configService,
            HycAuthStateService authStateService,
            HycSecretCipher cipher,
            @Value("${hyc.sync.callback.check-file-dir:./hyc-check}") String checkFileDir
    ) {
        this.protocol = protocol;
        this.configService = configService;
        this.authStateService = authStateService;
        this.cipher = cipher;
        this.checkFileDir = Path.of(checkFileDir).toAbsolutePath().normalize();
    }

    @PostMapping(value = HycConfigService.TICKET_CALLBACK_PATH, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> receiveTicket(jakarta.servlet.http.HttpServletRequest request) throws IOException {
        byte[] bytes = request.getInputStream().readNBytes((int) HycCallbackSecurityConfig.MAX_CALLBACK_BODY_BYTES + 1);
        if (bytes.length > HycCallbackSecurityConfig.MAX_CALLBACK_BODY_BYTES) {
            return ResponseEntity.status(413).body(ChanjetTicketProtocol.REPLY_FAIL);
        }
        try {
            String body = new String(bytes, StandardCharsets.UTF_8);
            String cipherText = protocol.extractCipherText(body);
            List<HycSyncConfig> candidates = configService.listConfigsWithMessageKey();
            Match match = decryptForTenant(cipherText, candidates);
            if (match == null) {
                log.warn("Chanjet push rejected: no tenant configuration matches the message key/appKey");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ChanjetTicketProtocol.REPLY_FAIL);
            }
            ChanjetTicketProtocol.TicketMessage msg = match.message();
            if (msg.isTicket()) {
                if (msg.appTicket() == null || msg.appTicket().isBlank()) {
                    log.warn("Chanjet APP_TICKET push for enterpriseId={} carried no appTicket; ignored",
                            match.config().getEnterpriseId());
                    return ResponseEntity.badRequest().body(ChanjetTicketProtocol.REPLY_FAIL);
                }
                HycAuthStateService.TicketSaveResult result = authStateService.saveTicket(
                        match.config(), msg.appTicket(), msg.id(), msg.time());
                log.info("Chanjet APP_TICKET push for enterpriseId={} -> {}",
                        match.config().getEnterpriseId(), result);
            } else if (msg.isTest()) {
                log.info("Chanjet APP_TEST push acknowledged for enterpriseId={}", match.config().getEnterpriseId());
            } else {
                log.info("Chanjet push for enterpriseId={} ignored (only APP_TICKET is stored)",
                        match.config().getEnterpriseId());
            }
            return ResponseEntity.ok(ChanjetTicketProtocol.REPLY_OK);
        } catch (HycBoundaryException | HycSyncException ex) {
            log.warn("Chanjet push rejected: {}", ex.getClass().getSimpleName());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ChanjetTicketProtocol.REPLY_FAIL);
        } catch (RuntimeException ex) {
            log.error("Chanjet push could not be processed ({})", ex.getClass().getSimpleName());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ChanjetTicketProtocol.REPLY_FAIL);
        }
    }

    @GetMapping(value = HycCallbackSecurityConfig.CHECK_FILE_PATTERN, produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> checkFile(jakarta.servlet.http.HttpServletRequest request) {
        String name = request.getRequestURI();
        int slash = name.lastIndexOf('/');
        String fileName = slash >= 0 ? name.substring(slash + 1) : name;
        if (!fileName.startsWith("CHANJET_CHECK") || !fileName.endsWith(".txt") || !SAFE_FILE_NAME.matcher(fileName).matches()) {
            return ResponseEntity.notFound().build();
        }
        Path resolved = checkFileDir.resolve(fileName).normalize();
        if (!resolved.startsWith(checkFileDir) || !Files.isRegularFile(resolved)) {
            log.warn("Chanjet check file requested but not deployed: {}", fileName);
            return ResponseEntity.notFound().build();
        }
        try {
            return ResponseEntity.ok(Files.readString(resolved, StandardCharsets.UTF_8));
        } catch (IOException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private record Match(HycSyncConfig config, ChanjetTicketProtocol.TicketMessage message) {
    }

    /** The push has no tenant identifier. Only a unique key and appKey pair can route it. */
    private Match decryptForTenant(String cipherText, List<HycSyncConfig> candidates) {
        Match match = null;
        for (HycSyncConfig config : candidates) {
            String key;
            try {
                key = cipher.decrypt(config.getEncryptKeyEncrypted());
            } catch (RuntimeException ex) {
                continue;
            }
            ChanjetTicketProtocol.TicketMessage msg;
            try {
                msg = protocol.parse(protocol.decrypt(cipherText, key));
            } catch (HycBoundaryException | IllegalArgumentException ex) {
                continue;
            }
            if (!msg.appKey().equals(config.getAppKey())) continue;
            if (match != null) {
                log.warn("Chanjet push rejected: ambiguous application binding");
                return null;
            }
            match = new Match(config, msg);
        }
        return match;
    }
}
