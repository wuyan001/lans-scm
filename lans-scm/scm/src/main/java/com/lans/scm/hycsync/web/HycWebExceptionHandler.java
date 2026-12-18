package com.lans.scm.hycsync.web;

import com.lans.scm.hycsync.exception.HycAccessDeniedException;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.util.Result;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = HycSyncController.class)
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
}
