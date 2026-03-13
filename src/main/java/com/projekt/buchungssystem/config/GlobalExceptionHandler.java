package com.projekt.buchungssystem.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(IllegalArgumentException.class)
    public String handleIllegalArgument(IllegalArgumentException ex, Model model) {
        model.addAttribute("fehlerCode", "400");
        model.addAttribute("fehlerTitel", "Ungültige Anfrage");
        model.addAttribute("fehlerMeldung", ex.getMessage());
        return "error/fehler";
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(IllegalStateException.class)
    public String handleIllegalState(IllegalStateException ex, Model model) {
        model.addAttribute("fehlerCode", "409");
        model.addAttribute("fehlerTitel", "Aktion nicht möglich");
        model.addAttribute("fehlerMeldung", ex.getMessage());
        return "error/fehler";
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(NoResourceFoundException.class)
    public String handleNotFound(Model model) {
        model.addAttribute("fehlerCode", "404");
        model.addAttribute("fehlerTitel", "Seite nicht gefunden");
        model.addAttribute("fehlerMeldung", "Die angeforderte Seite existiert nicht.");
        return "error/fehler";
    }

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(Exception.class)
    public String handleGeneric(Exception ex, Model model) {
        log.error("Unbehandelter Fehler", ex);
        model.addAttribute("fehlerCode", "500");
        model.addAttribute("fehlerTitel", "Interner Serverfehler");
        model.addAttribute("fehlerMeldung", "Ein unerwarteter Fehler ist aufgetreten. Bitte versuche es später erneut.");
        return "error/fehler";
    }
}
