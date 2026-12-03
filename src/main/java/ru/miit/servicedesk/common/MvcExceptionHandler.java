package ru.miit.servicedesk.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice(basePackages = "ru.miit.servicedesk")
@Order(Ordered.LOWEST_PRECEDENCE)
public class MvcExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(MvcExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    ModelAndView notFound(NotFoundException exception) {
        return view("error/404", HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ModelAndView forbidden(AccessDeniedException exception) {
        return view("error/403", HttpStatus.FORBIDDEN, "Недостаточно прав для выполнения операции");
    }

    @ExceptionHandler(Exception.class)
    ModelAndView unexpected(Exception exception) {
        log.error("Unhandled browser request error", exception);
        return view("error/500", HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера");
    }

    private ModelAndView view(String name, HttpStatus status, String message) {
        ModelAndView result = new ModelAndView(name);
        result.setStatus(status);
        result.addObject("errorMessage", message);
        return result;
    }
}
