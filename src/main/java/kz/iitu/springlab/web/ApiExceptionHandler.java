package kz.iitu.springlab.web;

import kz.iitu.springlab.catalog.BookNotFoundException;
import kz.iitu.springlab.security.InvalidScopeException;
import kz.iitu.springlab.shelf.ShelfNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * One place that turns exceptions into RFC 9457 problem details for the REST API.
 * Extending ResponseEntityExceptionHandler also gives a 400 problem detail for failed Bean Validation.
 */
@RestControllerAdvice(assignableTypes = {BookRestController.class, AuthController.class, ShelfController.class})
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BookNotFoundException.class)
    ProblemDetail bookNotFound(BookNotFoundException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problem.setTitle("Book not found");
        return problem;
    }

    @ExceptionHandler(ShelfNotFoundException.class)
    ProblemDetail shelfNotFound(ShelfNotFoundException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problem.setTitle("Shelf not found");
        return problem;
    }

    @ExceptionHandler(InvalidScopeException.class)
    ProblemDetail invalidScope(InvalidScopeException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setTitle("Invalid scope");
        return problem;
    }

    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail badCredentials(AuthenticationException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Bad credentials");
        problem.setTitle("Authentication failed");
        return problem;
    }
}
