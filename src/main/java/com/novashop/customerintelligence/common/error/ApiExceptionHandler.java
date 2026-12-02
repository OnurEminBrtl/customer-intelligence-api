package com.novashop.customerintelligence.common.error;

import com.novashop.customerintelligence.customer.service.CustomerNotFoundException;
import com.novashop.customerintelligence.customer.service.DuplicateEmailException;
import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import com.novashop.customerintelligence.segmentation.service.ExportLimitExceededException;
import com.novashop.customerintelligence.report.service.InvalidRfmRequestException;
import com.novashop.customerintelligence.customer.service.CustomerHasOrdersException;
import com.novashop.customerintelligence.order.domain.InvalidOrderChangeException;
import com.novashop.customerintelligence.order.service.OrderNotFoundException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(CustomerNotFoundException.class)
    ResponseEntity<Object> notFound(CustomerNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), "CUSTOMER_NOT_FOUND");
    }

    @ExceptionHandler(DuplicateEmailException.class)
    ResponseEntity<Object> duplicateEmail(DuplicateEmailException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), "DUPLICATE_EMAIL");
    }

    @ExceptionHandler(InvalidPaginationException.class)
    ResponseEntity<Object> invalidPagination(InvalidPaginationException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), "INVALID_PAGINATION");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var body = ProblemDetail.forStatusAndDetail(status, "Request validation failed.");
        body.setProperty("code", "VALIDATION_FAILED");
        var errors = new LinkedHashMap<String, String>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        body.setProperty("errors", errors);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var detail = ProblemDetail.forStatusAndDetail(status, "The request could not be processed.");
        detail.setProperty("code", "HTTP_" + status.value());
        return new ResponseEntity<>(detail, headers, status);
    }

    @ExceptionHandler(OrderNotFoundException.class)
    ResponseEntity<Object> orderNotFound(OrderNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), "ORDER_NOT_FOUND");
    }

    @ExceptionHandler(InvalidOrderChangeException.class)
    ResponseEntity<Object> invalidOrderChange(InvalidOrderChangeException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), "INVALID_ORDER_CHANGE");
    }

    @ExceptionHandler(CustomerHasOrdersException.class)
    ResponseEntity<Object> customerHasOrders(CustomerHasOrdersException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), "CUSTOMER_HAS_ORDERS");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<Object> concurrentOrderChange(ObjectOptimisticLockingFailureException exception) {
        return problem(HttpStatus.CONFLICT, "The record was modified concurrently. Fetch it and retry.", "CONCURRENT_MODIFICATION");
    }
    @ExceptionHandler(InvalidRfmRequestException.class)
    ResponseEntity<Object> invalidRfmRequest(InvalidRfmRequestException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), "INVALID_RFM_REQUEST");
    }
    @ExceptionHandler(ExportLimitExceededException.class)
    ResponseEntity<Object> exportLimit(ExportLimitExceededException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), "EXPORT_LIMIT_EXCEEDED");
    }
    @ExceptionHandler(com.novashop.customerintelligence.campaign.service.CampaignException.class)
    ResponseEntity<Object> campaign(com.novashop.customerintelligence.campaign.service.CampaignException e) {
        return problem(e.status(), e.getMessage(), e.code());
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception exception) {
        // Do not log exception messages/SQL, which can contain customer data.
        logger.error("Request failed with exception type: " + exception.getClass().getSimpleName());
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.", "INTERNAL_ERROR");
    }

    private ResponseEntity<Object> problem(HttpStatus status, String detail, String code) {
        var body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setProperty("code", code);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body);
    }
}
