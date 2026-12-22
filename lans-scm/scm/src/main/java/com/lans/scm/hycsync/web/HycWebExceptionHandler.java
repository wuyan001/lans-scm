package com.lans.scm.hycsync.web;

import com.lans.scm.hycsync.exception.HycAccessDeniedException;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Management API error mapping. Only the sanitized code/message of the module exceptions is
 * returned; unexpected exceptions are logged by class only, never with their payload, so no
 * upstream body or credential can leak into a response.
 */
@Slf4j
@RestControllerAdvice(assignableTypes = {HycSyncController.class, ChanjetTicketController.class})
public class HycWebExceptionHandler {

    @ExceptionHandler(HycAccessDeniedException.class)
    public ResponseEntity<Result> handleAccessDenied(HycAccessDeniedException ex) {
        Result result = new Result();
        result.setCode(HttpStatus.FORBIDDEN.value());
        result.setMsg(ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
    }

    @ExceptionHandler(HycBoundaryException.class)
    public ResponseEntity<Result> handleBoundary(HycBoundaryException ex) {
        return ResponseEntity.ok(Result.error(ex.getCode() + ": " + ex.getMessage()));
    }

    @ExceptionHandler(HycSyncException.class)
    public ResponseEntity<Result> handleSync(HycSyncException ex) {
        return ResponseEntity.ok(Result.error(ex.getCode() + ": " + ex.getMessage()));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Result> handleUnexpected(RuntimeException ex) {
        log.error("HYC management API unexpected failure ({})", ex.getClass().getSimpleName());
        return ResponseEntity.ok(Result.error("INTERNAL_ERROR: HYC sync request failed (" + ex.getClass().getSimpleName() + ")"));
    }
}
